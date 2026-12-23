package cn.xiaoyi.codevault.service;

import cn.xiaoyi.codevault.model.dto.LoginDTO;
import cn.xiaoyi.codevault.model.dto.RegisterDTO;
import cn.xiaoyi.codevault.model.dto.ResetPasswordDTO;
import cn.xiaoyi.codevault.model.vo.LoginVO;
import cn.xiaoyi.codevault.model.vo.UserVO;

// 认证业务接口
public interface AuthService {

    LoginVO register(RegisterDTO registerDTO);

    LoginVO login(LoginDTO loginDTO);

    // 通过专用邮箱凭证修改密码，成功后必须重新登录
    void resetPassword(ResetPasswordDTO dto);

    UserVO currentUser();
}
