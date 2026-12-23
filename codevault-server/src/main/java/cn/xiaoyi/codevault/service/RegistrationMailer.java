// 验证邮件只投递至表单校验通过的单个邮箱
package cn.xiaoyi.codevault.service;

import cn.xiaoyi.codevault.common.BusinessException;
import cn.xiaoyi.codevault.common.ErrorCode;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationMailer {

    private final JavaMailSender sender;
    private final MailProperties properties;

    // 未配置时明确失败，不创建可用的邮箱验证码
    public void checkConfigured() {
        if (!StringUtils.hasText(properties.getUsername()) || !StringUtils.hasText(properties.getPassword())) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "暂未配置发件邮箱，请联系管理员");
        }
    }

    // SMTP 确认接收邮件后调用方才可保存验证码
    public void send(String email, String code, long minutes, String action) {
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(properties.getUsername(), "CodeVault 码仓");
            helper.setTo(email);
            helper.setSubject("CodeVault 码仓" + action + "验证码");
            helper.setText("""
                    <div style="color:#17352c;font:16px/1.8 sans-serif">
                      <strong>CodeVault 码仓</strong>
                      <p>请在%s页面输入以下邮箱验证码</p>
                      <strong style="font-size:30px;letter-spacing:5px;color:#008562">%s</strong>
                      <p>验证码在 %d 分钟内有效，仅限本次%s使用，请勿转发。</p>
                      <p>如果你没有申请%s，请忽略此邮件。</p>
                    </div>
                    """.formatted(action, code, minutes, action, action), true);
            sender.send(message);
        } catch (MessagingException | UnsupportedEncodingException | MailException e) {
            // 邮件异常可能包含收件地址与原文，日志仅记录异常类型
            log.warn("验证邮件发送失败，异常类型 {}", e.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "邮件发送失败，请稍后重试或联系管理员");
        }
    }
}
