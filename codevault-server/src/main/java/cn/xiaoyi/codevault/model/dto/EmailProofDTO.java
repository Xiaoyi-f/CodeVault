// 校验邮箱验证码和发送回执，具体用途由服务端接口指定
package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class EmailProofDTO extends EmailDTO {

    @NotBlank(message = "请先获取邮箱验证码")
    @Pattern(regexp = "^[a-f0-9]{32}$", message = "请重新获取邮箱验证码")
    private String verificationId;

    // 字符串接收，保留六位数字中的前导零
    @NotBlank(message = "请输入邮箱验证码")
    @Pattern(regexp = "^[0-9]{6}$", message = "邮箱验证码为六位数字")
    private String emailCode;
}
