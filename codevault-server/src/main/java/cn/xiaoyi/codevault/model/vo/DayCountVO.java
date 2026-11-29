package cn.xiaoyi.codevault.model.vo;

import lombok.Data;

// 每日复习量 用于学习曲线
@Data
public class DayCountVO {

    private String day;

    private Integer count;
}
