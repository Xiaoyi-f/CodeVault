// 邮箱输入基类，注册、发码和登录共用同一规范化规则
package cn.xiaoyi.codevault.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import lombok.Getter;

@Getter
public class EmailDTO {

    // 仅接收单个邮箱，限制本地部分长度并排除空格、换行与收件人分隔符
    @NotBlank(message = "请填写邮箱")
    @Size(max = 254, message = "邮箱过长")
    @Email(message = "请输入有效的邮箱地址")
    @Pattern(regexp = "^[a-z0-9._%+'-]{1,64}@[a-z0-9.-]+[.][a-z]{2,63}$", message = "请输入有效的邮箱地址")
    private String email;

    // 在参数校验前处理大小写，避免同一地址占用多个冷却窗口
    public void setEmail(String value) {
        this.email = value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }
}
