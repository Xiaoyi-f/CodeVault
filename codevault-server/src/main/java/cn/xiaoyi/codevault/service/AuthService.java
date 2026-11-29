package cn.xiaoyi.codevault.service;

import cn.xiaoyi.codevault.model.dto.LoginDTO;
import cn.xiaoyi.codevault.model.dto.RegisterDTO;
import cn.xiaoyi.codevault.model.vo.LoginVO;
import cn.xiaoyi.codevault.model.vo.UserVO;

// 认证业务接口
public interface AuthService {

    LoginVO register(RegisterDTO registerDTO);

    LoginVO login(LoginDTO loginDTO);

    UserVO currentUser();
}
