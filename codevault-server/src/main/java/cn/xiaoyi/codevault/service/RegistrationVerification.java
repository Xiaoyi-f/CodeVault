// 注册和密码重置共用一次性图片验证，邮箱回执按用途隔离
package cn.xiaoyi.codevault.service;

import cn.hutool.crypto.digest.DigestUtil;
import cn.xiaoyi.codevault.common.BusinessException;
import cn.xiaoyi.codevault.common.ErrorCode;
import cn.xiaoyi.codevault.mapper.UserMapper;
import cn.xiaoyi.codevault.model.dto.EmailCodeDTO;
import cn.xiaoyi.codevault.model.dto.EmailProofDTO;
import cn.xiaoyi.codevault.model.dto.RegisterDTO;
import cn.xiaoyi.codevault.model.dto.ResetPasswordDTO;
import cn.xiaoyi.codevault.model.po.UserPO;
import cn.xiaoyi.codevault.model.vo.CaptchaVO;
import cn.xiaoyi.codevault.model.vo.EmailCodeVO;
import cn.xiaoyi.codevault.utils.CaptchaRenderer;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationVerification {

    public static final String INVALID_RESET_CODE = "邮箱验证码错误或已失效，请检查或重新获取";
    private static final String PREFIX = "codevault:register:";
    private static final String RESET_PREFIX = "codevault:password-reset:";
    private static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"; // 去掉相似字符
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration IMAGE_TTL = Duration.ofMinutes(2); // 图片有效期
    private static final Duration MAIL_TTL = Duration.ofMinutes(5); // 邮件有效期
    private static final Duration COOLDOWN = Duration.ofSeconds(60); // 同一邮箱重发间隔
    private static final int ATTEMPTS = 5; // 每封邮件最多允许五次错误

    // 固定窗口的首次计数与过期时间同时写入
    private static final DefaultRedisScript<Long> COUNT = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
            return count
            """, Long.class);

    // 新邮件投递成功才替换旧回执，重发时重置试错次数
    private static final DefaultRedisScript<Long> SAVE = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[2]) ~= ARGV[1] then return 0 end
            redis.call('HSET', KEYS[1], 'id', ARGV[1], 'digest', ARGV[2], 'left', ARGV[3])
            return redis.call('EXPIRE', KEYS[1], ARGV[4])
            """, Long.class);

    // 比对、扣减和删除必须原子完成，迟到的旧回执不占用新邮件的次数
    private static final DefaultRedisScript<Long> CONSUME = new DefaultRedisScript<>("""
            if redis.call('HGET', KEYS[1], 'id') ~= ARGV[1] then return 0 end
            if redis.call('HGET', KEYS[1], 'digest') == ARGV[2] then
                redis.call('DEL', KEYS[1])
                return 1
            end
            if redis.call('HINCRBY', KEYS[1], 'left', -1) <= 0 then
                redis.call('DEL', KEYS[1])
                return 0
            end
            return -1
            """, Long.class);

    private final StringRedisTemplate redis;
    private final CaptchaRenderer renderer;
    private final RegistrationMailer mailer;
    private final UserMapper userMapper;
    private final TaskExecutor applicationTaskExecutor;

    // 创建独立挑战，多标签页互不覆盖
    public CaptchaVO createCaptcha(String source) {
        limit("image:" + source, 60, 60); // 每个来源每分钟最多生成 60 张
        String id = newId();
        StringBuilder answer = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            answer.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        String image = renderer.render(answer.toString());
        redis.opsForValue().set(PREFIX + "image:" + id, digest(id, answer.toString()), IMAGE_TTL);
        return new CaptchaVO(id, image);
    }

    // 注册保留同步发信结果
    public EmailCodeVO sendCode(EmailCodeDTO dto, String source) {
        return requestCode(dto, source, false);
    }

    // 找回密码对所有邮箱返回相同格式的回执
    public EmailCodeVO sendResetCode(EmailCodeDTO dto, String source) {
        return requestCode(dto, source, true);
    }

    // 图片挑战和总发送上限共用，两种用途分别冷却
    private EmailCodeVO requestCode(EmailCodeDTO dto, String source, boolean reset) {
        String id = dto.getCaptchaId();
        String expected = redis.opsForValue().getAndDelete(PREFIX + "image:" + id);
        if (!digest(id, dto.getCaptchaCode().toUpperCase(Locale.ROOT)).equals(expected)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片验证码错误或已过期，请重新填写");
        }
        mailer.checkConfigured();
        String email = dto.getEmail();
        String address = DigestUtil.sha256Hex(email);
        String cooldownKey = (reset ? RESET_PREFIX : PREFIX) + "cooldown:" + address;
        String receipt = newId();
        if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(cooldownKey, receipt, COOLDOWN))) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "验证码发送过于频繁，请稍后再试");
        }

        // 反代下来源可能为同一网关，同时按收件邮箱限制发送量
        limit("source:" + source, 30, 60); // 每个来源每分钟最多 30 封
        limit("address:" + address, 10, 3600); // 同一邮箱每小时最多 10 封
        if (reset) {
            // 将查号和投递放到后台，接口响应不依赖是否存在账号或 SMTP 耗时
            applicationTaskExecutor.execute(() -> deliverReset(email, cooldownKey, receipt));
        } else {
            deliver(email, PREFIX + "mail:" + address, cooldownKey, receipt, "注册");
        }
        return new EmailCodeVO(receipt, COOLDOWN.toSeconds(), MAIL_TTL.toSeconds());
    }

    // 仅投递给已登记的邮箱，投递失败时不生成有效凭证
    private void deliverReset(String email, String cooldownKey, String receipt) {
        try {
            UserPO user = userMapper.selectOne(new LambdaQueryWrapper<UserPO>()
                    .select(UserPO::getId, UserPO::getEmail).eq(UserPO::getEmail, email));
            if (user != null && email.equals(user.getEmail())) {
                deliver(user.getEmail(), resetKey(email, user.getId()), cooldownKey, receipt, "重置密码");
            }
        } catch (RuntimeException e) {
            log.warn("找回密码邮件处理失败，异常类型 {}", e.getClass().getSimpleName());
        }
    }

    // SMTP 确认后才写入验证码，过期的投递任务不能覆盖后来的回执
    private void deliver(String email, String key, String cooldownKey, String receipt, String action) {
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        mailer.send(email, code, MAIL_TTL.toMinutes(), action);
        Long saved = redis.execute(SAVE, List.of(key, cooldownKey), receipt,
                digest(receipt, code), String.valueOf(ATTEMPTS), String.valueOf(MAIL_TTL.toSeconds()));
        if (!Long.valueOf(1).equals(saved)) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "验证码暂不可用，请稍后重新获取");
        }
    }

    // 注册只受理对应邮箱最后一封邮件的有效回执
    public void consume(RegisterDTO dto) {
        Long result = consume(dto, PREFIX + "mail:" + DigestUtil.sha256Hex(dto.getEmail()));
        if (!Long.valueOf(1).equals(result)) {
            String reason = Long.valueOf(-1).equals(result) ? "邮箱验证码错误" : "验证已失效，请重新获取邮箱验证码";
            throw new BusinessException(ErrorCode.PARAMS_ERROR, reason);
        }
    }

    // 重置凭证额外绑定原账号，邮箱被重新注册也无法复用
    public void consumeReset(ResetPasswordDTO dto, Long userId) {
        if (!Long.valueOf(1).equals(consume(dto, resetKey(dto.getEmail(), userId)))) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, INVALID_RESET_CODE);
        }
    }

    // 邮箱和用户编号同时匹配才允许重置
    private String resetKey(String email, Long userId) {
        return RESET_PREFIX + "mail:" + userId + ":" + DigestUtil.sha256Hex(email);
    }

    // 同一凭证只能成功使用一次
    private Long consume(EmailProofDTO dto, String key) {
        String id = dto.getVerificationId();
        return redis.execute(CONSUME, List.of(key), id, digest(id, dto.getEmailCode()));
    }

    // 达到限额后停止生成图片或发送邮件
    private void limit(String scope, int maximum, int seconds) {
        Long count = redis.execute(COUNT, List.of(PREFIX + "rate:" + scope), String.valueOf(seconds));
        if (count == null || count > maximum) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "操作过于频繁，请稍后再试");
        }
    }

    // 随机标识不包含邮箱信息
    private String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    // 缓存只存本次挑战的摘要
    private String digest(String id, String value) {
        return DigestUtil.sha256Hex(id + ":" + value);
    }
}
