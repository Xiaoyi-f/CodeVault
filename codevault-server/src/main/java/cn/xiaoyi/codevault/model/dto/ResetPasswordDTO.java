// 找回密码需要邮箱凭证和新密码，密码长度与注册规则一致
package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordDTO extends EmailProofDTO {

    @NotBlank(message = "请输入新密码")
    @Size(min = 6, max = 32, message = "新密码长度为 6 到 32 位")
    private String newPassword;
}
