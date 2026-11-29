package cn.xiaoyi.codevault.model.vo;

import lombok.Data;

// 登录成功出参 令牌与用户信息一起返回
@Data
public class LoginVO {

    private String token;

    private UserVO user;
}
