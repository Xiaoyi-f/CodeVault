package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

// 片段分页入参 页码从 1 开始
@Data
public class SnippetQueryDTO {

    @Min(value = 1, message = "页码不能小于1")
    private long current = 1;

    @Min(value = 1, message = "每页条数不能小于1")
    @Max(value = 100, message = "每页条数不能超过100")
    private long size = 12;

    // 语言允许任意值 与保存端一致 只限制长度
    @Size(max = 20, message = "语言不能超过20字")
    private String lang;

    private String category;

    private String keyword;

    private String tag;

    @Pattern(regexp = "^(0|1)?$", message = "收藏参数只能是 0 或 1")
    private String favorite;

    @Min(value = 0, message = "掌握度不能小于0")
    @Max(value = 5, message = "掌握度不能大于5")
    private Integer masteryMax;

    private Boolean onlyDue;

    // 只看熟练 掌握度满 5 星
    private Boolean mastered;
}
