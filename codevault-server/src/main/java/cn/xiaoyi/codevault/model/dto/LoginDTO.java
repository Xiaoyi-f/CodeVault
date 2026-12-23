package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

// 邮箱密码登录，沿用已有密码校验方式
@Getter
@Setter
public class LoginDTO extends EmailDTO {

    @NotBlank(message = "密码不能为空")
    private String password;
}
