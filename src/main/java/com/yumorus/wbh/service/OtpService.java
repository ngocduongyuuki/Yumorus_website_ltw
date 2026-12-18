package com.yumorus.wbh.service;

import com.yumorus.wbh.entity.OtpToken;
import com.yumorus.wbh.entity.OtpType;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.OtpTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpTokenRepository otpTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.otp.expiration-minutes:5}")
    private int expirationMinutes;

    @Value("${app.otp.max-attempts:5}")
    private int maxAttempts;

    @Value("${app.otp.resend-cooldown-seconds:60}")
    private int resendCooldownSeconds;

    public int getExpirationMinutes() {
        return expirationMinutes;
    }

    /**
     * Sinh OTP 6 so moi (vo hieu hoa cac OTP cu cung loai), tra ve ma goc de gui email.
     */
    @Transactional
    public String generate(User user, OtpType type) {
        otpTokenRepository.findTopByUserAndTypeOrderByCreatedAtDesc(user, type).ifPresent(last -> {
            long elapsed = Duration.between(last.getCreatedAt(), LocalDateTime.now()).toSeconds();
            if (elapsed < resendCooldownSeconds) {
                throw new AppException(HttpStatus.TOO_MANY_REQUESTS,
                        "Vui lòng đợi " + (resendCooldownSeconds - elapsed) + " giây trước khi yêu cầu mã mới");
            }
        });
        otpTokenRepository.invalidateActive(user, type);

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        otpTokenRepository.save(OtpToken.builder()
                .user(user)
                .type(type)
                .codeHash(passwordEncoder.encode(code))
                .expiresAt(LocalDateTime.now().plusMinutes(expirationMinutes))
                .build());
        return code;
    }

    /**
     * Kiem tra OTP. Chay trong transaction rieng de so lan nhap sai va trang thai "da dung"
     * van duoc luu ke ca khi nghiep vu ben ngoai nem loi.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = AppException.class)
    public void verify(User user, OtpType type, String code) {
        OtpToken otp = otpTokenRepository.findTopByUserAndTypeAndUsedFalseOrderByCreatedAtDesc(user, type)
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST,
                        "Mã OTP không hợp lệ hoặc đã được sử dụng, vui lòng yêu cầu mã mới"));

        if (otp.isExpired()) {
            otp.setUsed(true);
            throw new AppException(HttpStatus.BAD_REQUEST, "Mã OTP đã hết hạn, vui lòng yêu cầu mã mới");
        }
        if (otp.getAttempts() >= maxAttempts) {
            otp.setUsed(true);
            throw new AppException(HttpStatus.BAD_REQUEST, "Bạn đã nhập sai quá nhiều lần, vui lòng yêu cầu mã mới");
        }
        if (!passwordEncoder.matches(code, otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            int remaining = maxAttempts - otp.getAttempts();
            if (remaining <= 0) {
                otp.setUsed(true);
                throw new AppException(HttpStatus.BAD_REQUEST, "Bạn đã nhập sai quá nhiều lần, vui lòng yêu cầu mã mới");
            }
            throw new AppException(HttpStatus.BAD_REQUEST, "Mã OTP không chính xác (còn " + remaining + " lần thử)");
        }
        // Thanh cong -> vo hieu hoa OTP de khong dung lai duoc
        otp.setUsed(true);
    }
}
