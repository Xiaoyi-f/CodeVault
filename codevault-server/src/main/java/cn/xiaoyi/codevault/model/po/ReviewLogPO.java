package cn.xiaoyi.codevault.model.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

// 复习日志实体 驱动学习曲线统计
@Data
@TableName("cv_review_log")
public class ReviewLogPO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long snippetId;

    private String result;

    private Integer intervalDays;

    private Integer costSeconds;

    private LocalDateTime createdAt;
}
