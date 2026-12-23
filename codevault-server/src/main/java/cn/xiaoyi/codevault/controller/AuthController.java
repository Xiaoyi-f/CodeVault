package cn.xiaoyi.codevault.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.xiaoyi.codevault.common.BaseResponse;
import cn.xiaoyi.codevault.common.ResultUtils;
import cn.xiaoyi.codevault.model.dto.EmailCodeDTO;
import cn.xiaoyi.codevault.model.dto.LoginDTO;
import cn.xiaoyi.codevault.model.dto.RegisterDTO;
import cn.xiaoyi.codevault.model.dto.ResetPasswordDTO;
import cn.xiaoyi.codevault.model.vo.CaptchaVO;
import cn.xiaoyi.codevault.model.vo.EmailCodeVO;
import cn.xiaoyi.codevault.model.vo.LoginVO;
import cn.xiaoyi.codevault.model.vo.UserVO;
import cn.xiaoyi.codevault.service.AuthService;
import cn.xiaoyi.codevault.service.RegistrationVerification;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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

    private final RegistrationVerification verification;

    // 防止浏览器或代理重复使用已经消费过的图片
    @GetMapping("/captcha")
    public BaseResponse<CaptchaVO> captcha(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return ResultUtils.success(verification.createCaptcha(request.getRemoteAddr()));
    }

    // 只接受有效的图片挑战，不从请求头信任客户端声称的地址
    @PostMapping("/email-code")
    public BaseResponse<EmailCodeVO> sendCode(@Valid @RequestBody EmailCodeDTO dto, HttpServletRequest request) {
        return ResultUtils.success(verification.sendCode(dto, request.getRemoteAddr()));
    }

    // 不暴露邮箱是否注册，只有该用途的验证码可用于重置
    @PostMapping("/password-reset/email-code")
    public BaseResponse<EmailCodeVO> sendResetCode(@Valid @RequestBody EmailCodeDTO dto, HttpServletRequest request) {
        return ResultUtils.success(verification.sendResetCode(dto, request.getRemoteAddr()));
    }

    // 重置成功不签发新令牌
    @PostMapping("/password-reset")
    public BaseResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordDTO dto) {
        authService.resetPassword(dto);
        return ResultUtils.success(null);
    }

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
