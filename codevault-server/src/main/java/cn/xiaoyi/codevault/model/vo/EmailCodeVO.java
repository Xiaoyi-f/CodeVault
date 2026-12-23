// 发送回执供网页绑定本次注册，验证码只通过邮件送达
package cn.xiaoyi.codevault.model.vo;

import java.io.Serializable;

public record EmailCodeVO(String verificationId, long retryAfter, long expiresIn) implements Serializable {

    private static final long serialVersionUID = 1L;
}
