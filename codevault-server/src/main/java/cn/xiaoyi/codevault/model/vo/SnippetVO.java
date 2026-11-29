package cn.xiaoyi.codevault.model.vo;

import java.time.LocalDateTime;
import lombok.Data;

// 片段列表出参 不含完整代码 只带预览
@Data
public class SnippetVO {

    private Long id;

    private String title;

    private String lang;

    private String category;

    private String description;

    private String preview;

    // 复习场景才填充 列表不返回
    private String content;

    private Integer lineCount;

    private String tags;

    private String source;

    private String sourceUrl;

    private Integer favorite;

    private Integer mastery;

    private Integer reviewCount;

    private Integer viewCount;

    private Integer noteCount;

    private LocalDateTime lastReviewAt;

    private LocalDateTime nextReviewAt;

    private LocalDateTime createdAt;
}
