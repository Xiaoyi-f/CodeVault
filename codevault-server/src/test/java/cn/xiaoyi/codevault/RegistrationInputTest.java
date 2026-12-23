// 注册基础校验不依赖外部资源，普通构建也会执行
package cn.xiaoyi.codevault;

import cn.xiaoyi.codevault.common.BusinessException;
import cn.xiaoyi.codevault.model.dto.RegisterDTO;
import cn.xiaoyi.codevault.service.RegistrationMailer;
import jakarta.validation.Validation;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class RegistrationInputTest {

    // 邮箱归一化、回执及六位验证码缺一不可
    @Test
    public void requireVerifiedEmail() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            RegisterDTO dto = new RegisterDTO();
            dto.setEmail(" Learn+Code@Example.invalid ");
            dto.setPassword(UUID.randomUUID().toString().substring(0, 15));
            assertEquals("learn+code@example.invalid", dto.getEmail());
            assertFalse(validator.validate(dto).isEmpty());
            dto.setVerificationId(UUID.randomUUID().toString().replace("-", ""));
            dto.setEmailCode("001234");
            assertTrue(validator.validate(dto).isEmpty());
            dto.setEmail("old_username");
            assertFalse(validator.validate(dto).isEmpty());
            dto.setEmail("a@example.invalid,b@example.invalid");
            assertFalse(validator.validate(dto).isEmpty());
        }
    }

    // 空配置不发信，不对前端返回虚假的发送成功
    @Test
    public void rejectUnconfiguredSender() {
        JavaMailSender sender = mock(JavaMailSender.class);
        RegistrationMailer mailer = new RegistrationMailer(sender, new MailProperties());
        assertThrows(BusinessException.class, mailer::checkConfigured);
        verifyNoInteractions(sender);
    }
}
