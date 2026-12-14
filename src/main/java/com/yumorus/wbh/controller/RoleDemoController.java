package com.yumorus.wbh.controller;

import com.yumorus.wbh.dto.ApiResponse;
import com.yumorus.wbh.security.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint mau minh hoa phan quyen theo Role (USER, VENDOR, ADMIN, SHIPPER) bang @PreAuthorize.
 * VENDOR ke thua quyen USER (RoleHierarchy trong SecurityConfig).
 */
@RestController
@RequestMapping("/api/demo")
public class RoleDemoController {

    @GetMapping("/authenticated")
    public ApiResponse<String> anyUser(@AuthenticationPrincipal UserPrincipal user) {
        return ok(user, "mọi người dùng đã đăng nhập");
    }

    @GetMapping("/user")
    @PreAuthorize("hasRole('USER')")
    public ApiResponse<String> user(@AuthenticationPrincipal UserPrincipal user) {
        return ok(user, "USER, VENDOR (kế thừa USER)");
    }

    @GetMapping("/vendor")
    @PreAuthorize("hasRole('VENDOR')")
    public ApiResponse<String> vendor(@AuthenticationPrincipal UserPrincipal user) {
        return ok(user, "VENDOR");
    }

    @GetMapping("/shipper")
    @PreAuthorize("hasRole('SHIPPER')")
    public ApiResponse<String> shipper(@AuthenticationPrincipal UserPrincipal user) {
        return ok(user, "SHIPPER");
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> admin(@AuthenticationPrincipal UserPrincipal user) {
        return ok(user, "ADMIN");
    }

    private ApiResponse<String> ok(UserPrincipal user, String allowed) {
        return ApiResponse.ok("Truy cập hợp lệ (cho phép: " + allowed + ")",
                "Xin chào " + user.getEmail() + " - role " + user.getRole());
    }
}
