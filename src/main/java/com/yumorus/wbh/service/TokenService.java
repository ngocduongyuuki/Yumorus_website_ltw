package com.yumorus.wbh.service;

import com.yumorus.wbh.entity.RefreshToken;
import com.yumorus.wbh.entity.RevokedToken;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.OtpTokenRepository;
import com.yumorus.wbh.repository.RefreshTokenRepository;
import com.yumorus.wbh.repository.RevokedTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;

/** Quan ly Refresh Token (luu DB, xoay vong) va Blacklist Access Token khi dang xuat. */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final OtpTokenRepository otpTokenRepository;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpirationMs;

    @Transactional
    public String createRefreshToken(User user) {
        byte[] bytes = new byte[64];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .tokenHash(sha256(raw))
                .expiresAt(LocalDateTime.now().plusNanos(refreshExpirationMs * 1_000_000L))
                .build());
        return raw;
    }

    /** Xac thuc va xoa refresh token cu (rotation). Tra ve user so huu token. */
    @Transactional
    public User consumeRefreshToken(String raw) {
        RefreshToken token = refreshTokenRepository.findByTokenHash(sha256(raw))
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED,
                        "Refresh token không hợp lệ hoặc đã bị thu hồi"));
        User user = token.getUser();
        refreshTokenRepository.delete(token);
        if (token.isExpired()) {
            throw new AppException(HttpStatus.UNAUTHORIZED, "Refresh token đã hết hạn, vui lòng đăng nhập lại");
        }
        return user;
    }

    @Transactional
    public void revokeRefreshToken(String raw, Long userId) {
        refreshTokenRepository.deleteByTokenHashAndUserId(sha256(raw), userId);
    }

    @Transactional
    public void revokeAllRefreshTokens(Long userId) {
        refreshTokenRepository.deleteAllByUserId(userId);
    }

    @Transactional
    public void blacklistAccessToken(String jti, Date expiration) {
        if (jti == null || revokedTokenRepository.existsByJti(jti)) {
            return;
        }
        revokedTokenRepository.save(RevokedToken.builder()
                .jti(jti)
                .expiresAt(LocalDateTime.ofInstant(expiration.toInstant(), ZoneId.systemDefault()))
                .build());
    }

    /** Don dep token/OTP het han moi gio. */
    @Scheduled(cron = "${app.token.cleanup-cron:0 0 * * * *}")
    @Transactional
    public void cleanupExpired() {
        LocalDateTime now = LocalDateTime.now();
        int r = refreshTokenRepository.deleteExpiredBefore(now);
        int b = revokedTokenRepository.deleteExpiredBefore(now);
        int o = otpTokenRepository.deleteExpiredBefore(now.minusDays(1));
        if (r + b + o > 0) {
            log.info("Token cleanup: {} refresh, {} blacklist, {} otp đã xóa", r, b, o);
        }
    }

    static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
