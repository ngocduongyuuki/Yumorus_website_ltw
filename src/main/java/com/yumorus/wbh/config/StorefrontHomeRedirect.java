package com.yumorus.wbh.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Chuyen trang goc "/" sang trang chu Guest "/home" (san pham ban > 10, tim kiem, loc).
 *
 * Ly do: "/" hien do HomeController + index.html (trang khung cua nhom truong) xu ly, va
 * RoleBasedSuccessHandler dua USER ve "/" sau khi dang nhap. File nay KHONG sua cac file do,
 * chi chuyen huong rieng request GET "/".
 *
 * Khi ghep code, nhom truong co the: xoa file nay, hoac tat bang app.storefront-home-redirect.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "app.storefront-home-redirect.enabled", havingValue = "true", matchIfMissing = true)
public class StorefrontHomeRedirect extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !("GET".equalsIgnoreCase(request.getMethod()) && (path.isEmpty() || "/".equals(path)));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String query = request.getQueryString();
        response.sendRedirect(request.getContextPath() + "/home" + (query != null ? "?" + query : ""));
    }
}
