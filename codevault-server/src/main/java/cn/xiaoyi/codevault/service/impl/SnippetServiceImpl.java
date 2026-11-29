package cn.xiaoyi.codevault.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.xiaoyi.codevault.common.BusinessException;
import cn.xiaoyi.codevault.common.ErrorCode;
import cn.xiaoyi.codevault.mapper.LineNoteMapper;
import cn.xiaoyi.codevault.mapper.SnippetMapper;
import cn.xiaoyi.codevault.model.dto.SnippetQueryDTO;
import cn.xiaoyi.codevault.model.dto.SnippetSaveDTO;
import cn.xiaoyi.codevault.model.po.LineNotePO;
import cn.xiaoyi.codevault.model.po.SnippetPO;
import cn.xiaoyi.codevault.model.vo.ImportResultVO;
import cn.xiaoyi.codevault.model.vo.NameValueVO;
import cn.xiaoyi.codevault.model.vo.SnippetDetailVO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import cn.xiaoyi.codevault.service.LineNoteService;
import cn.xiaoyi.codevault.service.SnippetService;
import cn.xiaoyi.codevault.utils.CacheUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

// 片段业务实现 只做业务 统计 SQL 在 mapper 全部按当前用户隔离
@Slf4j
@Service
@RequiredArgsConstructor
public class SnippetServiceImpl extends ServiceImpl<SnippetMapper, SnippetPO> implements SnippetService {

    private final SnippetMapper snippetMapper;

    private final LineNoteMapper lineNoteMapper;

    private final LineNoteService lineNoteService;

    private final CacheUtils cacheUtils;

    // 分类字典缓存 key 前缀 与 TTL 秒
    private static final String CACHE_CATEGORY_PREFIX = "snippet:categories:";

    private static final long CACHE_CATEGORY_TTL = 300L;

    // 标签云缓存 key 前缀 与 TTL 秒
    private static final String CACHE_TAG_PREFIX = "snippet:tags:";

    private static final long CACHE_TAG_TTL = 300L;

    // 预览截断长度
    private static final int PREVIEW_LENGTH = 160;

    @Override
    public IPage<SnippetVO> pageSnippet(SnippetQueryDTO queryDTO) {
        Page<SnippetPO> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        boolean onlyDue = Boolean.TRUE.equals(queryDTO.getOnlyDue());
        boolean onlyMastered = Boolean.TRUE.equals(queryDTO.getMastered());
        Integer favorite = StringUtils.hasText(queryDTO.getFavorite())
                ? Integer.valueOf(queryDTO.getFavorite())
                : null;
        LambdaQueryWrapper<SnippetPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SnippetPO::getUserId, currentUserId())
                .eq(StringUtils.hasText(queryDTO.getLang()), SnippetPO::getLang, queryDTO.getLang())
                .eq(StringUtils.hasText(queryDTO.getCategory()), SnippetPO::getCategory, queryDTO.getCategory())
                .eq(favorite != null, SnippetPO::getFavorite, favorite)
                .like(StringUtils.hasText(queryDTO.getTag()), SnippetPO::getTags, queryDTO.getTag())
                .le(queryDTO.getMasteryMax() != null, SnippetPO::getMastery, queryDTO.getMasteryMax())
                .and(StringUtils.hasText(queryDTO.getKeyword()), inner -> inner
                        .like(SnippetPO::getTitle, queryDTO.getKeyword())
                        .or().like(SnippetPO::getDescription, queryDTO.getKeyword())
                        .or().like(SnippetPO::getTags, queryDTO.getKeyword())
                        .or().like(SnippetPO::getContent, queryDTO.getKeyword()));
        if (onlyDue) {
            wrapper.lt(SnippetPO::getMastery, 5)
                    .and(inner -> inner.isNull(SnippetPO::getNextReviewAt)
                            .or().le(SnippetPO::getNextReviewAt, LocalDateTime.now()))
                    .orderByAsc(SnippetPO::getNextReviewAt);
        }
        if (onlyMastered) {
            wrapper.eq(SnippetPO::getMastery, 5);
        }
        wrapper.orderByDesc(SnippetPO::getId);
        IPage<SnippetPO> poPage = snippetMapper.selectPage(page, wrapper);
        Map<Long, Integer> noteCountMap = countNotes(poPage.getRecords());
        return poPage.convert(po -> toVO(po, noteCountMap.getOrDefault(po.getId(), 0)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SnippetDetailVO getDetail(Long id) {
        SnippetPO po = getOwned(id);
        // 浏览量自增 同时冻结 updated_at 避免污染编辑时间
        UpdateWrapper<SnippetPO> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", id).eq("user_id", currentUserId())
                .setSql("view_count = view_count + 1, updated_at = updated_at");
        snippetMapper.update(null, wrapper);
        SnippetDetailVO detailVO = new SnippetDetailVO();
        fillBase(detailVO, po);
        detailVO.setContent(po.getContent());
        detailVO.setLines(lineNoteService.listBySnippet(id));
        detailVO.setViewCount(po.getViewCount() == null ? 1 : po.getViewCount() + 1);
        return detailVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveSnippet(SnippetSaveDTO saveDTO) {
        SnippetPO po = buildPO(saveDTO);
        po.setFavorite(0);
        po.setMastery(0);
        po.setReviewCount(0);
        po.setViewCount(0);
        // 新片段立刻进入复习队列
        po.setNextReviewAt(LocalDateTime.now());
        try {
            snippetMapper.insert(po);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "相同标题与内容的片段已存在");
        }
        lineNoteService.replaceLines(po.getId(), saveDTO.getLines());
        clearCache();
        return po.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSnippet(SnippetSaveDTO saveDTO) {
        if (saveDTO.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "片段 id 不能为空");
        }
        getOwned(saveDTO.getId());
        SnippetPO po = buildPO(saveDTO);
        po.setId(saveDTO.getId());
        try {
            snippetMapper.updateById(po);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "相同标题与内容的片段已存在");
        }
        // 代码内容变了 行号可能错位 全量覆盖旧注解
        lineNoteService.replaceLines(saveDTO.getId(), saveDTO.getLines());
        clearCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeSnippet(Long id) {
        getOwned(id);
        snippetMapper.deleteById(id);
        clearCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer toggleFavorite(Long id) {
        SnippetPO exist = getOwned(id);
        int target = (exist.getFavorite() != null && exist.getFavorite() == 1) ? 0 : 1;
        UpdateWrapper<SnippetPO> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", id)
                .eq("user_id", currentUserId())
                .set("favorite", target)
                .setSql("updated_at = updated_at");
        snippetMapper.update(null, wrapper);
        return target;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMastery(Long id, Integer mastery) {
        if (mastery == null || mastery < 0 || mastery > 5) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "掌握度只能是 0 到 5");
        }
        getOwned(id);
        UpdateWrapper<SnippetPO> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", id)
                .eq("user_id", currentUserId())
                .set("mastery", mastery)
                .setSql("updated_at = updated_at");
        snippetMapper.update(null, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportResultVO importSnippets(List<SnippetSaveDTO> list) {
        if (list == null || list.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "导入内容为空");
        }
        List<SnippetPO> candidates = new ArrayList<>();
        Set<String> fingerprints = new HashSet<>();
        Map<String, SnippetSaveDTO> dtoMap = new LinkedHashMap<>();
        for (SnippetSaveDTO dto : list) {
            if (!StringUtils.hasText(dto.getTitle()) || !StringUtils.hasText(dto.getContent())) {
                continue;
            }
            SnippetPO po = buildPO(dto);
            // 单次请求内部先去重 避免自己撞唯一索引
            if (!fingerprints.add(po.getFingerprint())) {
                continue;
            }
            po.setFavorite(0);
            po.setMastery(0);
            po.setReviewCount(0);
            po.setViewCount(0);
            po.setNextReviewAt(LocalDateTime.now());
            candidates.add(po);
            dtoMap.put(po.getFingerprint(), dto);
        }
        if (candidates.isEmpty()) {
            return new ImportResultVO(list.size(), 0, list.size());
        }
        List<String> allFingerprints = candidates.stream().map(SnippetPO::getFingerprint).collect(Collectors.toList());
        List<SnippetPO> exists = snippetMapper.selectList(new LambdaQueryWrapper<SnippetPO>()
                .select(SnippetPO::getFingerprint)
                .eq(SnippetPO::getUserId, currentUserId())
                .in(SnippetPO::getFingerprint, allFingerprints));
        Set<String> existSet = exists.stream().map(SnippetPO::getFingerprint).collect(Collectors.toSet());
        int inserted = 0;
        for (SnippetPO po : candidates) {
            if (existSet.contains(po.getFingerprint())) {
                continue;
            }
            try {
                snippetMapper.insert(po);
                SnippetSaveDTO dto = dtoMap.get(po.getFingerprint());
                if (po.getId() != null && dto != null) {
                    lineNoteService.replaceLines(po.getId(), dto.getLines());
                }
                inserted++;
            } catch (DuplicateKeyException e) {
                log.warn("导入跳过重复片段 title={}", po.getTitle());
            }
        }
        clearCache();
        return new ImportResultVO(list.size(), inserted, list.size() - inserted);
    }

    @Override
    public List<NameValueVO> listCategories() {
        return cacheUtils.getOrLoadList(categoryKey(), CACHE_CATEGORY_TTL, NameValueVO.class, () -> {
            QueryWrapper<SnippetPO> wrapper = new QueryWrapper<>();
            wrapper.select("lang", "category", "COUNT(*) AS total")
                    .eq("user_id", currentUserId())
                    .groupBy("lang", "category")
                    .orderByDesc("total");
            List<Map<String, Object>> rows = snippetMapper.selectMaps(wrapper);
            List<NameValueVO> result = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                String name = row.get("lang") + "/" + row.get("category");
                Object total = row.get("total");
                int value = total == null ? 0 : Integer.parseInt(String.valueOf(total));
                result.add(new NameValueVO(name, value));
            }
            return result;
        });
    }

    @Override
    public List<NameValueVO> listTagCloud() {
        return cacheUtils.getOrLoadList(tagKey(), CACHE_TAG_TTL, NameValueVO.class, () -> {
            QueryWrapper<SnippetPO> wrapper = new QueryWrapper<>();
            wrapper.select("tags").isNotNull("tags").eq("user_id", currentUserId());
            List<Map<String, Object>> rows = snippetMapper.selectMaps(wrapper);
            Map<String, Integer> counter = new LinkedHashMap<>();
            for (Map<String, Object> row : rows) {
                Object tags = row.get("tags");
                if (tags == null) {
                    continue;
                }
                for (String tag : String.valueOf(tags).split(",")) {
                    String key = tag.trim();
                    if (key.isEmpty()) {
                        continue;
                    }
                    counter.merge(key, 1, Integer::sum);
                }
            }
            return counter.entrySet().stream()
                    .sorted((a, b) -> b.getValue() - a.getValue())
                    .limit(40)
                    .map(entry -> new NameValueVO(entry.getKey(), entry.getValue()))
                    .collect(Collectors.toList());
        });
    }

    // 当前登录用户 id 所有片段读写都以此为隔离边界
    private Long currentUserId() {
        return StpUtil.getLoginIdAsLong();
    }

    // 取当前用户名下的片段 不存在或不是本人的都按不存在处理
    private SnippetPO getOwned(Long id) {
        SnippetPO po = snippetMapper.selectOne(new LambdaQueryWrapper<SnippetPO>()
                .eq(SnippetPO::getId, id)
                .eq(SnippetPO::getUserId, currentUserId()));
        if (po == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "片段不存在");
        }
        return po;
    }

    // 分类缓存 key 按用户隔离
    private String categoryKey() {
        return CACHE_CATEGORY_PREFIX + currentUserId();
    }

    // 标签缓存 key 按用户隔离
    private String tagKey() {
        return CACHE_TAG_PREFIX + currentUserId();
    }

    // 组装实体 行数指纹与归属用户一起算好
    private SnippetPO buildPO(SnippetSaveDTO saveDTO) {
        SnippetPO po = new SnippetPO();
        po.setUserId(currentUserId());
        po.setTitle(saveDTO.getTitle().trim());
        po.setLang(saveDTO.getLang().trim());
        po.setCategory(saveDTO.getCategory().trim());
        po.setDescription(saveDTO.getDescription());
        po.setContent(saveDTO.getContent());
        po.setLineCount(countLines(saveDTO.getContent()));
        po.setTags(saveDTO.getTags());
        po.setSource(saveDTO.getSource());
        po.setSourceUrl(saveDTO.getSourceUrl());
        po.setFingerprint(buildFingerprint(currentUserId(), saveDTO.getLang(), saveDTO.getTitle(), saveDTO.getContent()));
        return po;
    }

    // 唯一指纹 用户加语言加标题加内容的 md5 保证不同用户之间互不冲突
    private String buildFingerprint(Long userId, String lang, String title, String content) {
        return SecureUtil.md5(userId + "|" + lang + "|" + title.trim() + "|" + content);
    }

    // 统计代码行数 空内容返回 0
    private int countLines(String content) {
        if (StrUtil.isBlank(content)) {
            return 0;
        }
        int count = 1;
        for (int i = 0; i < content.length(); i++) {
            if (content.charAt(i) == '\n') {
                count++;
            }
        }
        return count;
    }

    // 填充列表出参的公共字段
    private void fillBase(SnippetVO vo, SnippetPO po) {
        vo.setId(po.getId());
        vo.setTitle(po.getTitle());
        vo.setLang(po.getLang());
        vo.setCategory(po.getCategory());
        vo.setDescription(po.getDescription());
        vo.setPreview(buildPreview(po.getContent()));
        vo.setLineCount(po.getLineCount());
        vo.setTags(po.getTags());
        vo.setSource(po.getSource());
        vo.setSourceUrl(po.getSourceUrl());
        vo.setFavorite(po.getFavorite());
        vo.setMastery(po.getMastery());
        vo.setReviewCount(po.getReviewCount());
        vo.setViewCount(po.getViewCount());
        vo.setLastReviewAt(po.getLastReviewAt());
        vo.setNextReviewAt(po.getNextReviewAt());
        vo.setCreatedAt(po.getCreatedAt());
    }

    private SnippetVO toVO(SnippetPO po, Integer noteCount) {
        SnippetVO vo = new SnippetVO();
        fillBase(vo, po);
        vo.setNoteCount(noteCount);
        return vo;
    }

    // 预览只取前 3 行并截断到固定长度
    private String buildPreview(String content) {
        if (StrUtil.isBlank(content)) {
            return "";
        }
        String[] lines = content.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        int max = Math.min(3, lines.length);
        for (int i = 0; i < max; i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(lines[i]);
        }
        String text = sb.toString();
        return text.length() > PREVIEW_LENGTH ? text.substring(0, PREVIEW_LENGTH) + "..." : text;
    }

    // 批量统计每个片段的注解条数 一次 in 查询
    private Map<Long, Integer> countNotes(List<SnippetPO> records) {
        if (records == null || records.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = records.stream().map(SnippetPO::getId).collect(Collectors.toList());
        List<LineNotePO> notes = lineNoteMapper.selectList(new LambdaQueryWrapper<LineNotePO>()
                .in(LineNotePO::getSnippetId, ids)
                .select(LineNotePO::getSnippetId));
        return notes.stream().collect(Collectors.groupingBy(
                LineNotePO::getSnippetId,
                Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));
    }

    private void clearCache() {
        cacheUtils.delete(categoryKey());
        cacheUtils.delete(tagKey());
    }
}
