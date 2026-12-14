package com.yumorus.wbh.dto.auth;

import com.yumorus.wbh.entity.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(
        @NotNull(message = "Role không được để trống (USER, VENDOR, ADMIN, SHIPPER)")
        Role role) {
}
