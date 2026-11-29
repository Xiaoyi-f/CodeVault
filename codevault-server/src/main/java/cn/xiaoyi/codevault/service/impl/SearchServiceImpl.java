package cn.xiaoyi.codevault.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.xiaoyi.codevault.mapper.SnippetMapper;
import cn.xiaoyi.codevault.model.po.SnippetPO;
import cn.xiaoyi.codevault.model.vo.NameValueVO;
import cn.xiaoyi.codevault.model.vo.SnippetVO;
import cn.xiaoyi.codevault.service.SearchService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

// 全局速查业务实现 关键词热度用 Redis zset 记录 按用户隔离
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final SnippetMapper snippetMapper;

    private final StringRedisTemplate stringRedisTemplate;

    // 搜索热度榜单 key 前缀
    private static final String RANK_SEARCH_PREFIX = "rank:search:";

    @Override
    public List<SnippetVO> quickSearch(String keyword, Integer limit) {
        if (!StringUtils.hasText(keyword)) {
            return new ArrayList<>();
        }
        int size = limit == null ? 20 : Math.min(Math.max(limit, 1), 50);
        // 顺手记一次热度 搜索词用空格合并成短语避免刷榜
        String phrase = keyword.trim();
        if (phrase.length() <= 40) {
            stringRedisTemplate.opsForZSet().incrementScore(rankKey(), phrase, 1);
        }
        LambdaQueryWrapper<SnippetPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SnippetPO::getUserId, currentUserId())
                .and(inner -> inner
                        .like(SnippetPO::getTitle, keyword)
                        .or().like(SnippetPO::getTags, keyword)
                        .or().like(SnippetPO::getDescription, keyword)
                        .or().like(SnippetPO::getContent, keyword))
                .orderByDesc(SnippetPO::getViewCount)
                .last("LIMIT " + size);
        List<SnippetPO> list = snippetMapper.selectList(wrapper);
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public List<NameValueVO> hotKeywords(Integer limit) {
        int size = limit == null ? 10 : Math.min(Math.max(limit, 1), 20);
        Set<ZSetOperations.TypedTuple<String>> top = stringRedisTemplate.opsForZSet()
                .reverseRangeWithScores(rankKey(), 0, size - 1);
        if (top == null) {
            return new ArrayList<>();
        }
        List<NameValueVO> result = new ArrayList<>();
        for (ZSetOperations.TypedTuple<String> tuple : top) {
            String name = tuple.getValue();
            double score = tuple.getScore() == null ? 0 : tuple.getScore();
            result.add(new NameValueVO(name, (int) score));
        }
        return result;
    }

    private Long currentUserId() {
        return StpUtil.getLoginIdAsLong();
    }

    private String rankKey() {
        return RANK_SEARCH_PREFIX + currentUserId();
    }

    private SnippetVO toVO(SnippetPO po) {
        SnippetVO vo = new SnippetVO();
        vo.setId(po.getId());
        vo.setTitle(po.getTitle());
        vo.setLang(po.getLang());
        vo.setCategory(po.getCategory());
        vo.setDescription(po.getDescription());
        vo.setLineCount(po.getLineCount());
        vo.setTags(po.getTags());
        vo.setMastery(po.getMastery());
        vo.setViewCount(po.getViewCount());
        return vo;
    }
}
