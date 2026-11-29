package cn.xiaoyi.codevault.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.xiaoyi.codevault.common.BusinessException;
import cn.xiaoyi.codevault.common.ErrorCode;
import cn.xiaoyi.codevault.mapper.UserMapper;
import cn.xiaoyi.codevault.model.dto.LoginDTO;
import cn.xiaoyi.codevault.model.dto.RegisterDTO;
import cn.xiaoyi.codevault.model.po.UserPO;
import cn.xiaoyi.codevault.model.vo.LoginVO;
import cn.xiaoyi.codevault.model.vo.UserVO;
import cn.xiaoyi.codevault.service.AuthService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 认证业务实现 密码用 BCrypt 加密 令牌由 Sa-Token 签发
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterDTO registerDTO) {
        String username = registerDTO.getUsername().trim();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户名已存在");
        }
        UserPO po = new UserPO();
        po.setUsername(username);
        po.setPassword(BCrypt.hashpw(registerDTO.getPassword()));
        userMapper.insert(po);
        // 回读一次拿到数据库生成的创建时间
        UserPO saved = userMapper.selectById(po.getId());
        return issueToken(saved);
    }

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        UserPO po = userMapper.selectOne(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getUsername, loginDTO.getUsername().trim()));
        if (po == null || !BCrypt.checkpw(loginDTO.getPassword(), po.getPassword())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户名或密码错误");
        }
        return issueToken(po);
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
        vo.setUsername(po.getUsername());
        vo.setCreatedAt(po.getCreatedAt());
        return vo;
    }
}
