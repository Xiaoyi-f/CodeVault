package cn.xiaoyi.codevault.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.xiaoyi.codevault.mapper.ReviewLogMapper;
import cn.xiaoyi.codevault.mapper.SnippetMapper;
import cn.xiaoyi.codevault.model.po.SnippetPO;
import cn.xiaoyi.codevault.model.vo.DayCountVO;
import cn.xiaoyi.codevault.model.vo.NameValueVO;
import cn.xiaoyi.codevault.model.vo.StatOverviewVO;
import cn.xiaoyi.codevault.service.StatService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// 统计业务实现 每次实时计算 保证看板数据真实最新
@Slf4j
@Service
@RequiredArgsConstructor
public class StatServiceImpl implements StatService {

    private final SnippetMapper snippetMapper;

    private final ReviewLogMapper reviewLogMapper;

    // 掌握度中文标签
    private static final Map<String, String> MASTERY_LABEL = Map.of(
            "0", "0 陌生",
            "1", "1 见过",
            "2", "2 模糊",
            "3", "3 会用",
            "4", "4 熟练",
            "5", "5 精通");

    @Override
    public StatOverviewVO overview() {
        Long userId = StpUtil.getLoginIdAsLong();
        StatOverviewVO vo = new StatOverviewVO();
        vo.setTotalCount(snippetMapper.selectCount(new LambdaQueryWrapper<SnippetPO>()
                .eq(SnippetPO::getUserId, userId)));
        vo.setMasteredCount(snippetMapper.selectCount(new LambdaQueryWrapper<SnippetPO>()
                .eq(SnippetPO::getUserId, userId)
                .eq(SnippetPO::getMastery, 5)));
        vo.setDueCount(snippetMapper.countDue(userId));
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        vo.setReviewedToday(reviewLogMapper.countSince(userId, todayStart));
        vo.setStreakDays(calcStreak(reviewLogMapper.listActiveDays(userId)));
        vo.setMasteryAvg(snippetMapper.avgMastery(userId));
        vo.setLangDist(snippetMapper.countByLang(userId));
        vo.setMasteryDist(labelMastery(snippetMapper.countByMastery(userId)));
        return vo;
    }

    private List<NameValueVO> labelMastery(List<NameValueVO> raw) {
        List<NameValueVO> result = new ArrayList<>();
        for (NameValueVO item : raw) {
            String label = MASTERY_LABEL.getOrDefault(item.getName(), item.getName());
            result.add(new NameValueVO(label, item.getValue()));
        }
        return result;
    }

    // 连续打卡天数 今天没复习就从昨天往前算
    private int calcStreak(List<DayCountVO> days) {
        if (days == null || days.isEmpty()) {
            return 0;
        }
        Set<String> set = days.stream().map(DayCountVO::getDay).collect(Collectors.toSet());
        LocalDate cursor = LocalDate.now();
        if (!set.contains(cursor.toString())) {
            cursor = cursor.minusDays(1);
        }
        int streak = 0;
        while (set.contains(cursor.toString())) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    @Override
    public List<DayCountVO> trend(Integer days) {
        int n = days == null ? 30 : Math.min(Math.max(days, 1), 365);
        Long userId = StpUtil.getLoginIdAsLong();
        LocalDate today = LocalDate.now();
        LocalDateTime start = today.minusDays(n - 1L).atStartOfDay();
        List<DayCountVO> raw = reviewLogMapper.countByDay(userId, start);
        Map<String, Integer> map = new LinkedHashMap<>();
        for (DayCountVO item : raw) {
            map.put(item.getDay(), item.getCount());
        }
        // 补全没有复习记录的空窗日
        List<DayCountVO> result = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String day = today.minusDays(n - 1L - i).toString();
            DayCountVO point = new DayCountVO();
            point.setDay(day);
            point.setCount(map.getOrDefault(day, 0));
            result.add(point);
        }
        return result;
    }
}
