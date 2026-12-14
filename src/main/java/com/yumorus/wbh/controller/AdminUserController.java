package com.yumorus.wbh.controller;

import com.yumorus.wbh.dto.ApiResponse;
import com.yumorus.wbh.dto.auth.UpdateRoleRequest;
import com.yumorus.wbh.dto.auth.UserResponse;
import com.yumorus.wbh.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** /api/admin/** da duoc chan o SecurityFilterChain (chi ADMIN); @PreAuthorize la lop bao ve thu 2. */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public ApiResponse<List<UserResponse>> list() {
        return ApiResponse.ok("Danh sách người dùng", userService.findAll());
    }

    @PutMapping("/{id}/role")
    public ApiResponse<UserResponse> updateRole(@PathVariable Long id, @Valid @RequestBody UpdateRoleRequest request) {
        return ApiResponse.ok("Cập nhật quyền thành công", userService.updateRole(id, request.role()));
    }
}
