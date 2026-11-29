package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

// 登录入参 用户名与密码
@Data
public class LoginDTO {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
