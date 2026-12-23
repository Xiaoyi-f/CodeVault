// 图片挑战只返回随机标识与 PNG 图片
package cn.xiaoyi.codevault.model.vo;

import java.io.Serializable;

public record CaptchaVO(String captchaId, String image) implements Serializable {

    private static final long serialVersionUID = 1L;
}
