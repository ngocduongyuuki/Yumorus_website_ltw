package com.yumorus.wbh.controller;

import com.yumorus.wbh.dto.ApiResponse;
import com.yumorus.wbh.dto.auth.*;
import com.yumorus.wbh.security.JwtAuthenticationFilter;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, 201,
                "Đăng ký thành công. Mã OTP đã được gửi tới email " + user.email(), user, null,
                java.time.LocalDateTime.now()));
    }

    @PostMapping("/verify-otp")
    public ApiResponse<UserResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ApiResponse.ok("Xác thực thành công, tài khoản đã được kích hoạt", authService.verifyRegisterOtp(request));
    }

    @PostMapping("/resend-otp")
    public ApiResponse<Void> resendOtp(@Valid @RequestBody EmailRequest request) {
        authService.resendRegisterOtp(request.email());
        return ApiResponse.ok("Đã gửi lại mã OTP tới email của bạn");
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Đăng nhập thành công", authService.login(request));
    }

    @PostMapping("/refresh-token")
    public ApiResponse<AuthResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.ok("Làm mới token thành công", authService.refreshToken(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest httpRequest,
                                    @AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody(required = false) LogoutRequest request) {
        String accessToken = JwtAuthenticationFilter.extractBearerToken(httpRequest);
        authService.logout(accessToken, request != null ? request.refreshToken() : null, principal);
        return ApiResponse.ok("Đăng xuất thành công");
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody EmailRequest request) {
        authService.forgotPassword(request.email());
        return ApiResponse.ok("Nếu email tồn tại trong hệ thống, mã OTP đặt lại mật khẩu đã được gửi tới email đó");
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.ok("Đặt lại mật khẩu thành công, vui lòng đăng nhập lại");
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok("Thông tin người dùng hiện tại", authService.currentUser(principal));
    }
}
