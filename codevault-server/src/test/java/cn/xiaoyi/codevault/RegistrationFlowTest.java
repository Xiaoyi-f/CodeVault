// 注册和找回密码集成测试只连接显式指定的本机测试库和回环 SMTP 收信端
package cn.xiaoyi.codevault;

import cn.xiaoyi.codevault.utils.CaptchaRenderer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

// 普通构建不连接任何本地数据库，需要显式指定两个隔离容器
@EnabledIfEnvironmentVariable(named = "CV_QA_MYSQL_PORT", matches = "[0-9]+")
@EnabledIfEnvironmentVariable(named = "CV_QA_REDIS_PORT", matches = "[0-9]+")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:${CV_QA_MYSQL_PORT}/codevault?allowPublicKeyRetrieval=true",
        "spring.datasource.password=${CV_QA_MYSQL_PASSWORD}",
        "spring.data.redis.host=127.0.0.1",
        "spring.data.redis.port=${CV_QA_REDIS_PORT}",
        "spring.data.redis.password=",
        "spring.task.execution.pool.core-size=1",
        "spring.mail.host=127.0.0.1",
        "spring.mail.username=sender@example.invalid",
        "spring.mail.password=${random.uuid}",
        "spring.mail.properties.mail.smtp.ssl.enable=false",
        "spring.mail.properties.mail.smtp.auth=false"
})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
public class RegistrationFlowTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private JavaMailSenderImpl sender;

    @Autowired
    private TaskExecutor applicationTaskExecutor;

    @SpyBean
    private CaptchaRenderer renderer;

    // 完整验证一次图片、邮件、建号、登录与取回资料的流程
    @Test
    public void verifyRegistration() throws Exception {
        String email = "qa" + UUID.randomUUID() + "@example.invalid";
        String password = UUID.randomUUID().toString().substring(0, 18);
        String id = captcha();
        String answer = lastAnswer();
        assertEquals(40000, send(email, id, "0000").path("code").asInt());
        assertEquals(40000, send(email, id, answer).path("code").asInt());

        ReceivedMail mail = deliver(email);
        String code = mail.code();
        String receipt = mail.receipt();

        // 同邮箱冷却，跨邮箱和错误验证码不能注册
        id = captcha();
        assertEquals(40000, send(email, id, lastAnswer()).get("code").asInt());
        assertEquals(40000, signup("other@example.invalid", password, receipt, code).get("code").asInt());
        String wrong = code.equals("000000") ? "000001" : "000000";
        assertEquals(40000, signup(email, password, receipt, wrong).get("code").asInt());
        JsonNode registered = signup(email, password, receipt, code);
        assertEquals(0, registered.get("code").asInt());
        assertEquals(email, registered.at("/data/user/email").asText());
        assertFalse(registered.at("/data/user").has("password"));
        assertTrue(signup(email, password, receipt, code).get("description").asText().contains("失效"));

        // 登录及当前用户接口使用同一邮箱标识
        JsonNode login = call(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("email", " " + email + " ", "password", password))));
        assertEquals(0, login.get("code").asInt());
        JsonNode me = call(get("/auth/me").header("satoken", login.at("/data/token").asText()));
        assertEquals(email, me.at("/data/email").asText());
        assertFalse(me.at("/data").has("username"));
    }

    // 同一封邮件累计五次错误后即使填写正确也应要求重新发信
    @Test
    public void invalidateAfterFiveMistakes() throws Exception {
        String email = "qa" + UUID.randomUUID() + "@example.invalid";
        String password = UUID.randomUUID().toString().substring(0, 18);
        ReceivedMail mail = deliver(email);
        String wrong = mail.code().equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            JsonNode failed = signup(email, password, mail.receipt(), wrong);
            assertEquals(40000, failed.get("code").asInt());
        }
        JsonNode invalid = signup(email, password, mail.receipt(), mail.code());
        assertEquals(40000, invalid.get("code").asInt());
        assertTrue(invalid.get("description").asText().contains("失效"));
    }

    // 真实建号后在两台设备上登录，重置后仅目标账号的全部会话失效
    @Test
    public void resetRevokesAllSessions() throws Exception {
        String email = "qa" + UUID.randomUUID() + "@example.invalid";
        String other = "qa" + UUID.randomUUID() + "@example.invalid";
        String original = UUID.randomUUID().toString().substring(0, 16);
        String replacement = UUID.randomUUID().toString().substring(0, 18);
        ReceivedMail registration = deliver(email);
        JsonNode account = signup(email, original, registration.receipt(), registration.code());
        String first = account.at("/data/token").asText();
        String second = login(email, original).at("/data/token").asText();
        assertFalse(first.equals(second));
        assertEquals(0, me(first).get("code").asInt());
        assertEquals(0, me(second).get("code").asInt());

        // 保留另一账号的独立会话，验证重置不会将其注销
        ReceivedMail otherMail = deliver(other);
        String unaffected = signup(other, original, otherMail.receipt(), otherMail.code()).at("/data/token").asText();
        assertEquals(40000, reset(email, replacement, registration).get("code").asInt());

        String challenge = captcha();
        assertEquals(40000, send(email, challenge, "0000", true).get("code").asInt());
        ReceivedMail mail = deliver(email, true);
        assertEquals(40000, send(email, captcha(), lastAnswer(), true).get("code").asInt());
        assertTrue(signup(email, replacement, mail.receipt(), mail.code()).get("description").asText().contains("失效"));
        assertEquals(40000, reset(other, replacement, mail).get("code").asInt());
        assertEquals(40000, reset(email, "abc", mail).get("code").asInt());
        String wrong = mail.code().equals("000000") ? "000001" : "000000";
        assertEquals(40000, reset(email, replacement, new ReceivedMail(mail.receipt(), wrong)).get("code").asInt());
        assertEquals(0, me(first).get("code").asInt());

        JsonNode done = reset(email, replacement, mail);
        assertEquals(0, done.get("code").asInt());
        assertTrue(done.path("data").isNull() || done.path("data").isMissingNode());
        assertEquals(40100, me(first).get("code").asInt());
        assertEquals(40100, me(second).get("code").asInt());
        assertEquals(0, me(unaffected).get("code").asInt());
        assertEquals(40000, reset(email, original, mail).get("code").asInt());
        assertEquals(40000, login(email, original).get("code").asInt());
        JsonNode login = login(email, replacement);
        assertEquals(0, login.get("code").asInt());
        assertEquals(account.at("/data/user/id"), login.at("/data/user/id"));
        assertEquals(0, me(login.at("/data/token").asText()).get("code").asInt());
    }

    // 陌生邮箱也能取得普通回执，但不触发邮件投递
    @Test
    public void unknownEmailGetsOnlyReceipt() throws Exception {
        String unknown = UUID.randomUUID() + "@example.invalid";
        try (ServerSocket smtp = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            sender.setPort(smtp.getLocalPort());
            smtp.setSoTimeout(200); // 等任务完成后再检查是否有待接收的邮件
            JsonNode response = send(unknown, captcha(), lastAnswer(), true);
            awaitDelivery();
            assertEquals(0, response.get("code").asInt());
            assertEquals(32, response.at("/data/verificationId").asText().length());
            assertEquals(60, response.at("/data/retryAfter").asInt());
            assertEquals(300, response.at("/data/expiresIn").asInt());
            assertFalse(response.path("data").has("emailCode"));
            assertThrows(java.net.SocketTimeoutException.class, smtp::accept);
        }
    }

    // 单线程测试队列中的空任务完成时，先前投递的回执已经写入 Redis
    private void awaitDelivery() throws Exception {
        CompletableFuture.runAsync(() -> {}, applicationTaskExecutor).get(15, TimeUnit.SECONDS);
    }

    // 登录与查询资料走真实拦截器
    private JsonNode login(String email, String password) throws Exception {
        return call(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("email", email, "password", password))));
    }

    // 分别携带两个设备独立的令牌
    private JsonNode me(String token) throws Exception {
        return call(get("/auth/me").header("satoken", token));
    }

    // 模拟前端提交重置表单
    private JsonNode reset(String email, String password, ReceivedMail mail) throws Exception {
        return call(post("/auth/password-reset").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("email", email, "newPassword", password,
                        "verificationId", mail.receipt(), "emailCode", mail.code()))));
    }

    // 接口回执与 SMTP 收到的邮件分别获取
    private record ReceivedMail(String receipt, String code) {
    }

    // 临时收信端接收实际 SMTP 字节，不把验证码写入测试报告
    private ReceivedMail deliver(String email) throws Exception {
        return deliver(email, false);
    }

    // 注册与重置分别验证邮件主题和实际验证码
    private ReceivedMail deliver(String email, boolean reset) throws Exception {
        try (ServerSocket smtp = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            smtp.setSoTimeout(15000); // 只等待本次测试的投递
            sender.setPort(smtp.getLocalPort());
            CompletableFuture<String> mail = CompletableFuture.supplyAsync(() -> receive(smtp, reset));
            String id = captcha();
            JsonNode sent = send(email.toUpperCase(java.util.Locale.ROOT), id, lastAnswer(), reset);
            assertEquals(0, sent.get("code").asInt());
            assertFalse(sent.path("data").has("emailCode"));
            assertEquals(60, sent.at("/data/retryAfter").asInt());
            assertEquals(300, sent.at("/data/expiresIn").asInt());
            String receipt = sent.at("/data/verificationId").asText();
            assertEquals(32, receipt.length());
            String code = mail.get(15, TimeUnit.SECONDS);
            awaitDelivery();
            return new ReceivedMail(receipt, code);
        }
    }

    // 只在测试上下文观察真实渲染器入参，生产接口没有明文答案
    private String lastAnswer() {
        ArgumentCaptor<String> answer = ArgumentCaptor.forClass(String.class);
        verify(renderer, atLeastOnce()).render(answer.capture());
        return answer.getValue();
    }

    // 保证图片是实际 PNG
    private String captcha() throws Exception {
        JsonNode data = call(get("/auth/captcha")).get("data");
        assertTrue(data.get("image").asText().startsWith("data:image/png;base64,iVBOR"));
        return data.get("captchaId").asText();
    }

    // 模拟前端申请邮件
    private JsonNode send(String email, String id, String answer) throws Exception {
        return send(email, id, answer, false);
    }

    // 接口决定用途，表单无法自行修改
    private JsonNode send(String email, String id, String answer, boolean reset) throws Exception {
        String path = reset ? "/auth/password-reset/email-code" : "/auth/email-code";
        return call(post(path).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("email", email, "captchaId", id, "captchaCode", answer))));
    }

    // 模拟前端提交注册回执
    private JsonNode signup(String email, String password, String receipt, String code) throws Exception {
        return call(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("email", email, "password", password,
                        "verificationId", receipt, "emailCode", code))));
    }

    // 使用真实控制器、参数校验与 Sa-Token 拦截器
    private JsonNode call(MockHttpServletRequestBuilder request) throws Exception {
        return mapper.readTree(mvc.perform(request).andReturn().getResponse().getContentAsByteArray());
    }

    // 最小回环收信端，只接收一封邮件，不转发也不落盘
    private static String receive(ServerSocket smtp, boolean reset) {
        try (Socket connection = smtp.accept();
             BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(connection.getOutputStream(), true, StandardCharsets.UTF_8)) {
            connection.setSoTimeout(10000); // 避免失败用例长期阻塞
            writer.print("220 localhost\r\n");
            writer.flush();
            StringBuilder raw = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.equals("QUIT")) {
                    writer.print("221 bye\r\n");
                    writer.flush();
                    break;
                }
                if (line.equals("DATA")) {
                    writer.print("354 send message\r\n");
                    writer.flush();
                    while ((line = reader.readLine()) != null && !line.equals(".")) {
                        raw.append(line).append("\r\n");
                    }
                }
                writer.print("250 ok\r\n");
                writer.flush();
            }
            // 用标准邮件库解析多段 MIME 与中文编码
            MimeMessage mail = new MimeMessage(Session.getInstance(new Properties()),
                    new ByteArrayInputStream(raw.toString().getBytes(StandardCharsets.UTF_8)));
            assertTrue(mail.getSubject().contains(reset ? "重置密码验证码" : "注册验证码"));
            Object content = mail.getContent();
            while (content instanceof Multipart parts) {
                content = parts.getBodyPart(0).getContent();
            }
            Matcher match = Pattern.compile(">([0-9]{6})</strong>").matcher(content.toString());
            assertTrue(match.find());
            return match.group(1);
        } catch (Exception e) {
            throw new IllegalStateException("隔离收信端未能解析邮件", e);
        }
    }
}
