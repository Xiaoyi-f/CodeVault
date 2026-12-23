package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// 邮箱注册，凭证由图片验证通过且邮件发送成功的请求签发
@Getter
@Setter
public class RegisterDTO extends EmailProofDTO {

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度 6 到 32 位")
    private String password;
}
