package cn.xiaoyi.codevault.model.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

// 行级注解实体 只存有笔记的行
@Data
@TableName("cv_line_note")
public class LineNotePO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long snippetId;

    private Integer lineNo;

    private String note;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
