package cn.xiaoyi.codevault.model.vo;

import java.time.LocalDateTime;
import lombok.Data;

// 用户出参 不含密码等敏感字段
@Data
public class UserVO {

    private Long id;

    private String username;

    private LocalDateTime createdAt;
}
