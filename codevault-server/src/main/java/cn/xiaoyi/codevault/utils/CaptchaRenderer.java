// 使用 JDK 绘制图片验证码，返回不包含答案文本的 PNG
package cn.xiaoyi.codevault.utils;

import cn.xiaoyi.codevault.common.BusinessException;
import cn.xiaoyi.codevault.common.ErrorCode;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.concurrent.ThreadLocalRandom;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

@Component
public class CaptchaRenderer {

    private static final int WIDTH = 148;
    private static final int HEIGHT = 48;

    // 背景干扰线和字形各自随机偏移，保留足够对比度
    public String render(String answer) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = image.createGraphics();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        try {
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(new Color(0xe4f8f0));
            canvas.fillRect(0, 0, WIDTH, HEIGHT);
            canvas.setColor(new Color(0x93d3bc));
            for (int i = 0; i < 10; i++) {
                canvas.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT),
                        random.nextInt(WIDTH), random.nextInt(HEIGHT));
            }

            // 每个字形单独旋转，避免后续字符累计倾斜
            canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 32));
            for (int i = 0; i < answer.length(); i++) {
                int x = 11 + i * 33 + random.nextInt(4);
                int y = 35 + random.nextInt(-3, 4);
                double rotation = random.nextDouble(-0.28, 0.28);
                canvas.rotate(rotation, x + 11, y - 12);
                canvas.setColor(new Color(12, random.nextInt(75, 119), random.nextInt(66, 110)));
                canvas.drawString(answer.substring(i, i + 1), x, y);
                canvas.rotate(-rotation, x + 11, y - 12);
            }
        } finally {
            canvas.dispose();
        }
        // 内存编码，不落盘缓存用户挑战
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片生成失败，请刷新");
        }
    }
}
