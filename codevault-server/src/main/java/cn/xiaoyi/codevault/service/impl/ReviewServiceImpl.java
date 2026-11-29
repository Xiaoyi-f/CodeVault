package cn.xiaoyi.codevault.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.xiaoyi.codevault.common.BusinessException;
import cn.xiaoyi.codevault.common.ErrorCode;
import cn.xiaoyi.codevault.mapper.ReviewLogMapper;
import cn.xiaoyi.codevault.mapper.SnippetMapper;
import cn.xiaoyi.codevault.model.dto.ReviewSubmitDTO;
import cn.xiaoyi.codevault.model.po.ReviewLogPO;
import cn.xiaoyi.codevault.model.po.SnippetPO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import cn.xiaoyi.codevault.service.ReviewService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 复习业务实现 固定间隔 忘了 1 天 想起 2 天 太简单 3 天 按用户隔离
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final SnippetMapper snippetMapper;

    private final ReviewLogMapper reviewLogMapper;

    // 复习间隔 天
    private static final int INTERVAL_AGAIN = 1;

    private static final int INTERVAL_GOOD = 2;

    private static final int INTERVAL_EASY = 3;

    @Override
    public List<SnippetVO> listDue(Integer limit) {
        int size = limit == null ? 20 : Math.min(Math.max(limit, 1), 100);
        LambdaQueryWrapper<SnippetPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SnippetPO::getUserId, currentUserId())
                .lt(SnippetPO::getMastery, 5)
                .and(inner -> inner.isNull(SnippetPO::getNextReviewAt)
                        .or().le(SnippetPO::getNextReviewAt, LocalDateTime.now()))
                .orderByAsc(SnippetPO::getNextReviewAt)
                .last("LIMIT " + size);
        List<SnippetPO> list = snippetMapper.selectList(wrapper);
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public List<SnippetVO> listCandidates(Integer limit) {
        int size = limit == null ? 200 : Math.min(Math.max(limit, 1), 500);
        LambdaQueryWrapper<SnippetPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SnippetPO::getUserId, currentUserId())
                .lt(SnippetPO::getMastery, 5)
                .orderByAsc(SnippetPO::getNextReviewAt)
                .orderByDesc(SnippetPO::getId)
                .last("LIMIT " + size);
        List<SnippetPO> list = snippetMapper.selectList(wrapper);
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer submit(ReviewSubmitDTO dto) {
        SnippetPO po = snippetMapper.selectOne(new LambdaQueryWrapper<SnippetPO>()
                .eq(SnippetPO::getId, dto.getSnippetId())
                .eq(SnippetPO::getUserId, currentUserId()));
        if (po == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "片段不存在");
        }
        int stage = po.getReviewCount() == null ? 0 : po.getReviewCount();
        int mastery = po.getMastery() == null ? 0 : po.getMastery();
        int intervalDays;
        if ("again".equals(dto.getResult())) {
            stage = 0;
            intervalDays = INTERVAL_AGAIN;
            mastery = Math.max(0, mastery - 1);
        } else if ("easy".equals(dto.getResult())) {
            stage = stage + 1;
            intervalDays = INTERVAL_EASY;
            mastery = Math.min(5, mastery + 2);
        } else {
            stage = stage + 1;
            intervalDays = INTERVAL_GOOD;
            mastery = Math.min(5, mastery + 1);
        }
        LocalDateTime now = LocalDateTime.now();
        SnippetPO update = new SnippetPO();
        update.setId(po.getId());
        update.setReviewCount(stage);
        update.setMastery(mastery);
        update.setLastReviewAt(now);
        update.setNextReviewAt(now.plusDays(intervalDays));
        snippetMapper.updateById(update);

        ReviewLogPO log = new ReviewLogPO();
        log.setUserId(currentUserId());
        log.setSnippetId(po.getId());
        log.setResult(dto.getResult());
        log.setIntervalDays(intervalDays);
        log.setCostSeconds(dto.getCostSeconds() == null ? 0 : dto.getCostSeconds());
        reviewLogMapper.insert(log);
        return intervalDays;
    }

    private Long currentUserId() {
        return StpUtil.getLoginIdAsLong();
    }

    private SnippetVO toVO(SnippetPO po) {
        SnippetVO vo = new SnippetVO();
        vo.setId(po.getId());
        vo.setTitle(po.getTitle());
        vo.setLang(po.getLang());
        vo.setCategory(po.getCategory());
        vo.setDescription(po.getDescription());
        vo.setPreview(buildPreview(po.getContent()));
        vo.setLineCount(po.getLineCount());
        vo.setTags(po.getTags());
        vo.setMastery(po.getMastery());
        vo.setReviewCount(po.getReviewCount());
        vo.setNextReviewAt(po.getNextReviewAt());
        vo.setContent(po.getContent());
        return vo;
    }

    // 预览只取前两行并截断 供候选列表区分
    private String buildPreview(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }
        String[] lines = content.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        int max = Math.min(2, lines.length);
        for (int i = 0; i < max; i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(lines[i]);
        }
        String text = sb.toString();
        return text.length() > 120 ? text.substring(0, 120) + "..." : text;
    }
}
