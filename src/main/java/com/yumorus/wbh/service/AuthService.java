package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.auth.*;
import com.yumorus.wbh.entity.OtpType;
import com.yumorus.wbh.entity.Role;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.UserRepository;
import com.yumorus.wbh.security.JwtService;
import com.yumorus.wbh.security.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String BAD_CREDENTIALS = "Email hoặc mật khẩu không đúng";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenService tokenService;
    private final OtpService otpService;
    private final EmailService emailService;

    // ======================== DANG KY + OTP ========================

    @Transactional
    public UserResponse register(RegisterRequest req) {
        if (!req.password().equals(req.confirmPassword())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mật khẩu nhập lại không khớp");
        }
        String email = normalizeEmail(req.email());
        userRepository.findByEmail(email).ifPresent(existing -> {
            throw new AppException(HttpStatus.CONFLICT, existing.isEnabled()
                    ? "Email đã được sử dụng"
                    : "Email đã đăng ký nhưng chưa kích hoạt. Vui lòng dùng chức năng gửi lại mã OTP");
        });

        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(req.password()))
                .fullName(req.fullName().trim())
                .phone(StringUtils.hasText(req.phone()) ? req.phone().trim() : null)
                .role(Role.USER)
                .enabled(false)
                .build();
        user = userRepository.save(user);

        sendOtp(user, OtpType.REGISTER);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse verifyRegisterOtp(VerifyOtpRequest req) {
        User user = userRepository.findByEmail(normalizeEmail(req.email()))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản với email này"));
        if (user.isEnabled()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Tài khoản đã được kích hoạt trước đó");
        }
        otpService.verify(user, OtpType.REGISTER, req.otp());
        user.setEnabled(true);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void resendRegisterOtp(String rawEmail) {
        User user = userRepository.findByEmail(normalizeEmail(rawEmail))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản với email này"));
        if (user.isEnabled()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Tài khoản đã được kích hoạt, không cần gửi lại mã");
        }
        sendOtp(user, OtpType.REGISTER);
    }

    // ======================== DANG NHAP / TOKEN ========================

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(normalizeEmail(req.email()))
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS));
        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new AppException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS);
        }
        if (!user.isEnabled()) {
            throw new AppException(HttpStatus.FORBIDDEN,
                    "Tài khoản chưa được kích hoạt. Vui lòng xác thực mã OTP đã gửi tới email");
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refreshToken(String rawRefreshToken) {
        User user = tokenService.consumeRefreshToken(rawRefreshToken);
        if (!user.isEnabled()) {
            throw new AppException(HttpStatus.FORBIDDEN, "Tài khoản chưa được kích hoạt hoặc đã bị khóa");
        }
        return issueTokens(user);
    }

    /**
     * Dang xuat: dua Access Token hien tai vao blacklist + thu hoi Refresh Token.
     */
    @Transactional
    public void logout(String accessToken, String refreshToken, UserPrincipal principal) {
        try {
            Claims claims = jwtService.parse(accessToken);
            tokenService.blacklistAccessToken(claims.getId(), claims.getExpiration());
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Logout với access token không hợp lệ: {}", e.getMessage());
        }
        if (StringUtils.hasText(refreshToken)) {
            tokenService.revokeRefreshToken(refreshToken.trim(), principal.getId());
        } else {
            tokenService.revokeAllRefreshTokens(principal.getId());
        }
    }

    // ======================== QUEN MAT KHAU ========================

    /**
     * Neu email ton tai -> gui OTP. Phan hoi luon giong nhau de tranh lo thong tin email nao da dang ky.
     */
    @Transactional
    public void forgotPassword(String rawEmail) {
        userRepository.findByEmail(normalizeEmail(rawEmail))
                .ifPresentOrElse(
                        user -> sendOtp(user, OtpType.RESET_PASSWORD),
                        () -> log.info("Forgot-password cho email không tồn tại: {}", rawEmail));
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mật khẩu nhập lại không khớp");
        }
        User user = userRepository.findByEmail(normalizeEmail(req.email()))
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST,
                        "Mã OTP không hợp lệ hoặc đã được sử dụng, vui lòng yêu cầu mã mới"));

        otpService.verify(user, OtpType.RESET_PASSWORD, req.otp());

        user.setPassword(passwordEncoder.encode(req.newPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        userRepository.save(user);
        // Dang xuat khoi moi thiet bi: refresh token bi xoa, access token cu bi chan boi passwordChangedAt
        tokenService.revokeAllRefreshTokens(user.getId());
    }

    // ======================== HELPERS ========================

    @Transactional(readOnly = true)
    public UserResponse currentUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .map(UserResponse::from)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(UserPrincipal.from(user));
        String refreshToken = tokenService.createRefreshToken(user);
        return AuthResponse.bearer(accessToken, refreshToken, jwtService.getAccessExpirationSeconds(),
                UserResponse.from(user));
    }

    private void sendOtp(User user, OtpType type) {
        String code = otpService.generate(user, type);
        String name = StringUtils.hasText(user.getFullName()) ? user.getFullName() : user.getEmail();
        emailService.sendOtpEmail(user.getEmail(), name, code, type, otpService.getExpirationMinutes());
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
