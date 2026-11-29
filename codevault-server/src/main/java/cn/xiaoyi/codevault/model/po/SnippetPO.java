package cn.xiaoyi.codevault.model.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

// 代码片段实体 字段与 cv_snippet 一一对应
@Data
@TableName("cv_snippet")
public class SnippetPO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String title;

    private String lang;

    private String category;

    private String description;

    private String content;

    private Integer lineCount;

    private String tags;

    private String source;

    private String sourceUrl;

    private String fingerprint;

    private Integer favorite;

    private Integer mastery;

    private Integer reviewCount;

    private Integer viewCount;

    private LocalDateTime lastReviewAt;

    private LocalDateTime nextReviewAt;

    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
