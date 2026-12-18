package com.yumorus.wbh.dto.auth;

import com.yumorus.wbh.entity.User;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        String role,
        String tier,
        boolean enabled,
        LocalDateTime createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                user.getRole().name(), user.getTier(), user.isEnabled(), user.getCreatedAt());
    }
}
