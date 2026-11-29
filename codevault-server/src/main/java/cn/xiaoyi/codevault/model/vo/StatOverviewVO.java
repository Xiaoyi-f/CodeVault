package cn.xiaoyi.codevault.model.vo;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

// 看板概览出参
@Data
public class StatOverviewVO {

    private Long totalCount;

    private Long masteredCount;

    private Long dueCount;

    private Long reviewedToday;

    private Integer streakDays;

    private Double masteryAvg;

    private List<NameValueVO> langDist = new ArrayList<>();

    private List<NameValueVO> masteryDist = new ArrayList<>();
}
