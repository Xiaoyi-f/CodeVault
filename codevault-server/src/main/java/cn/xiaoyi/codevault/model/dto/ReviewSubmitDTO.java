package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

// 提交一次复习结果
@Data
public class ReviewSubmitDTO {

    @NotNull(message = "片段 id 不能为空")
    private Long snippetId;

    @Pattern(regexp = "again|good|easy", message = "结果只能是 again good easy")
    private String result = "good";

    @Min(value = 0, message = "耗时不能小于0")
    @Max(value = 3600, message = "耗时不能超过3600秒")
    private Integer costSeconds = 0;
}
