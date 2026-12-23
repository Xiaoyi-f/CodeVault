package cn.xiaoyi.codevault.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.xiaoyi.codevault.common.BusinessException;
import cn.xiaoyi.codevault.common.ErrorCode;
import cn.xiaoyi.codevault.mapper.UserMapper;
import cn.xiaoyi.codevault.model.dto.LoginDTO;
import cn.xiaoyi.codevault.model.dto.RegisterDTO;
import cn.xiaoyi.codevault.model.dto.ResetPasswordDTO;
import cn.xiaoyi.codevault.model.po.UserPO;
import cn.xiaoyi.codevault.model.vo.LoginVO;
import cn.xiaoyi.codevault.model.vo.UserVO;
import cn.xiaoyi.codevault.service.AuthService;
import cn.xiaoyi.codevault.service.RegistrationVerification;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 认证业务实现 密码用 BCrypt 加密 令牌由 Sa-Token 签发
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;

    private final RegistrationVerification verification;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterDTO registerDTO) {
        // 验证码只能原子消费一次，验证通过前不泄露邮箱是否已注册
        verification.consume(registerDTO);
        String email = registerDTO.getEmail();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getEmail, email));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "该邮箱已注册，请直接登录");
        }
        UserPO po = new UserPO();
        po.setEmail(email);
        po.setPassword(BCrypt.hashpw(registerDTO.getPassword()));
        // 唯一索引处理并发注册，不向前端返回数据库异常
        try {
            userMapper.insert(po);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "该邮箱已注册，请直接登录");
        }
        // 回读一次拿到数据库生成的创建时间
        UserPO saved = userMapper.selectById(po.getId());
        return issueToken(saved);
    }

    // 登录与重置按同一用户行串行处理，防止旧密码在重置完成后签发令牌
    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(LoginDTO loginDTO) {
        UserPO po = userMapper.selectOne(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getEmail, loginDTO.getEmail()).last("FOR UPDATE"));
        if (po == null || !BCrypt.checkpw(loginDTO.getPassword(), po.getPassword())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "邮箱或密码错误");
        }
        return issueToken(po);
    }

    // 先检查一次性凭证，再只更新目标用户的密码并注销全部设备
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(ResetPasswordDTO dto) {
        UserPO user = userMapper.selectOne(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getEmail, dto.getEmail()).last("FOR UPDATE"));
        // 未注册和失效回执采用同一提示
        if (user == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, RegistrationVerification.INVALID_RESET_CODE);
        }
        verification.consumeReset(dto, user.getId());
        if (BCrypt.checkpw(dto.getNewPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "新密码不能与原密码相同，请重新获取验证码");
        }

        // 密码与其他资料分开写入，更新失败时不发放任何登录凭证
        int changed = userMapper.update(null, new LambdaUpdateWrapper<UserPO>()
                .eq(UserPO::getId, user.getId())
                .set(UserPO::getPassword, BCrypt.hashpw(dto.getNewPassword())));
        if (changed != 1) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "密码重置失败，请重新获取验证码后再试");
        }
        StpUtil.logout(user.getId());
    }

    @Override
    public UserVO currentUser() {
        Long userId = StpUtil.getLoginIdAsLong();
        UserPO po = userMapper.selectById(userId);
        if (po == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN, "登录状态已失效");
        }
        return toVO(po);
    }

    // 签发令牌并组装出参
    private LoginVO issueToken(UserPO po) {
        StpUtil.login(po.getId());
        LoginVO vo = new LoginVO();
        vo.setToken(StpUtil.getTokenValue());
        vo.setUser(toVO(po));
        return vo;
    }

    private UserVO toVO(UserPO po) {
        UserVO vo = new UserVO();
        vo.setId(po.getId());
        vo.setEmail(po.getEmail());
        vo.setCreatedAt(po.getCreatedAt());
        return vo;
    }
}
