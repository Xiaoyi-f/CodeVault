package cn.xiaoyi.codevault.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.xiaoyi.codevault.common.BaseResponse;
import cn.xiaoyi.codevault.common.ResultUtils;
import cn.xiaoyi.codevault.model.dto.LoginDTO;
import cn.xiaoyi.codevault.model.dto.RegisterDTO;
import cn.xiaoyi.codevault.model.vo.LoginVO;
import cn.xiaoyi.codevault.model.vo.UserVO;
import cn.xiaoyi.codevault.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 认证接口 注册登录登出与当前用户
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // 注册 成功后直接登录
    @PostMapping("/register")
    public BaseResponse<LoginVO> register(@Valid @RequestBody RegisterDTO registerDTO) {
        return ResultUtils.success(authService.register(registerDTO));
    }

    // 登录
    @PostMapping("/login")
    public BaseResponse<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        return ResultUtils.success(authService.login(loginDTO));
    }

    // 登出
    @PostMapping("/logout")
    public BaseResponse<Void> logout() {
        StpUtil.logout();
        return ResultUtils.success(null);
    }

    // 当前登录用户
    @GetMapping("/me")
    public BaseResponse<UserVO> me() {
        return ResultUtils.success(authService.currentUser());
    }
}
