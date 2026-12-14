package com.yumorus.wbh.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

/**
 * Dang nhap web thanh cong: neu truoc do bi chan o trang nao thi quay lai trang do,
 * nguoc lai chuyen huong theo role (ADMIN -> /admin, VENDOR -> /vendor, SHIPPER -> /shipper, USER -> /).
 */
public class RoleBasedSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) {
        for (var authority : authentication.getAuthorities()) {
            switch (authority.getAuthority()) {
                case "ROLE_ADMIN": return "/admin";
                case "ROLE_VENDOR": return "/vendor";
                case "ROLE_SHIPPER": return "/shipper";
                default: break;
            }
        }
        return "/";
    }
}
