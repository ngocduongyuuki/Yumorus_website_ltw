package com.yumorus.wbh.service;

import com.yumorus.wbh.entity.OtpType;
import com.yumorus.wbh.exception.AppException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.UnsupportedEncodingException;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    @Value("${app.mail.from-name:YUMORUS}")
    private String fromName;

    public void sendOtpEmail(String to, String displayName, String otp, OtpType type, int expirationMinutes) {
        String subject;
        String intro;
        if (type == OtpType.REGISTER) {
            subject = "[YUMORUS] Mã xác thực đăng ký tài khoản";
            intro = "Cảm ơn bạn đã đăng ký tài khoản YUMORUS. Vui lòng dùng mã dưới đây để kích hoạt tài khoản:";
        } else {
            subject = "[YUMORUS] Mã xác thực đặt lại mật khẩu";
            intro = "Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn. Mã xác thực của bạn là:";
        }
        String html = """
                <div style="font-family:Arial,sans-serif;max-width:520px;margin:auto;padding:24px;border:1px solid #eee">
                  <h2 style="letter-spacing:4px;margin:0 0 16px">YUMORUS</h2>
                  <p>Xin chào <b>%s</b>,</p>
                  <p>%s</p>
                  <p style="font-size:32px;font-weight:bold;letter-spacing:8px;text-align:center;
                            background:#111;color:#d4af37;padding:16px;border-radius:8px">%s</p>
                  <p>Mã có hiệu lực trong <b>%d phút</b> và chỉ sử dụng được một lần.</p>
                  <p style="color:#888;font-size:12px">Nếu bạn không thực hiện yêu cầu này, hãy bỏ qua email.
                     Tuyệt đối không chia sẻ mã cho bất kỳ ai.</p>
                </div>
                """.formatted(HtmlUtils.htmlEscape(displayName), intro, otp, expirationMinutes);
        send(to, subject, html);
    }

    public void send(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(fromAddress, fromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            log.error("Gửi email tới {} thất bại: {}", to, e.getMessage());
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Không thể gửi email lúc này, vui lòng thử lại sau");
        }
    }
}
