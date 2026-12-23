// 申请邮箱验证码需要提交同一张图片的标识与答案
package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmailCodeDTO extends EmailDTO {

    @NotBlank(message = "请先刷新验证码图片")
    @Pattern(regexp = "^[a-f0-9]{32}$", message = "图片已失效，请刷新")
    private String captchaId;

    // 校验内容时不区分字母大小写
    @NotBlank(message = "请输入图片验证码")
    @Pattern(regexp = "^[a-zA-Z0-9]{4}$", message = "请输入四位图片验证码")
    private String captchaCode;
}
