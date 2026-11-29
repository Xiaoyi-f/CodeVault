package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

// 片段新增与修改入参 行注解跟随主表一起提交
@Data
public class SnippetSaveDTO {

    private Long id;

    @NotBlank(message = "标题不能为空")
    @Size(max = 120, message = "标题不能超过120字")
    private String title;

    @NotBlank(message = "语言不能为空")
    private String lang;

    @NotBlank(message = "分类不能为空")
    @Size(max = 50, message = "分类不能超过50字")
    private String category;

    @Size(max = 500, message = "说明不能超过500字")
    private String description;

    @NotBlank(message = "代码不能为空")
    private String content;

    @Size(max = 255, message = "标签不能超过255字")
    private String tags;

    @Size(max = 100, message = "来源不能超过100字")
    private String source;

    @Size(max = 500, message = "来源地址不能超过500字")
    private String sourceUrl;

    @Valid
    private List<LineNoteItem> lines = new ArrayList<>();

    // 单行注解 行号从 1 开始
    @Data
    public static class LineNoteItem {

        @NotNull(message = "行号不能为空")
        @Min(value = 1, message = "行号不能小于1")
        private Integer lineNo;

        @NotBlank(message = "注解不能为空")
        @Size(max = 500, message = "注解不能超过500字")
        private String note;
    }
}
