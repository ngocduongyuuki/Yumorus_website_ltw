package com.yumorus.wbh.security;

import com.yumorus.wbh.repository.RevokedTokenRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * Doc "Authorization: Bearer <token>", xac thuc JWT va dat Authentication vao SecurityContext.
 * Khi token loi, filter KHONG tu tra loi ma ghi ly do vao request attribute; neu endpoint can dang nhap,
 * RestAuthenticationEntryPoint se tra 401 kem ly do do.
 * Filter chi duoc gan vao SecurityFilterChain cua /api/** (xem SecurityConfig).
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String AUTH_ERROR_ATTRIBUTE = "yumorus.jwt.error";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final RevokedTokenRepository revokedTokenRepository;

    public static String extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = extractBearerToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            String error = authenticate(token, request);
            if (error != null) {
                request.setAttribute(AUTH_ERROR_ATTRIBUTE, error);
            }
        }
        chain.doFilter(request, response);
    }

    /** @return null neu xac thuc thanh cong, nguoc lai la ly do that bai. */
    private String authenticate(String token, HttpServletRequest request) {
        try {
            Claims claims = jwtService.parse(token);
            if (revokedTokenRepository.existsByJti(claims.getId())) {
                return "Token đã bị thu hồi (người dùng đã đăng xuất)";
            }
            UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(claims.getSubject());
            if (!principal.isEnabled()) {
                return "Tài khoản chưa được kích hoạt hoặc đã bị khóa";
            }
            if (principal.getPasswordChangedAt() != null) {
                Instant changedAt = principal.getPasswordChangedAt()
                        .atZone(ZoneId.systemDefault()).toInstant().truncatedTo(ChronoUnit.SECONDS);
                if (claims.getIssuedAt().toInstant().isBefore(changedAt)) {
                    return "Token không còn hiệu lực do mật khẩu đã được thay đổi";
                }
            }
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            return null;
        } catch (ExpiredJwtException e) {
            return "Token đã hết hạn";
        } catch (JwtException | IllegalArgumentException e) {
            return "Token không hợp lệ";
        } catch (UsernameNotFoundException e) {
            return "Người dùng của token không còn tồn tại";
        }
    }
}
