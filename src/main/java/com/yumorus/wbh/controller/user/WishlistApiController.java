package com.yumorus.wbh.controller.user;

import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.UserPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import com.yumorus.wbh.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Nut "Thich" (AJAX, dung session dang nhap web + CSRF).
 * Loi (404, 401/403) tra JSON nho GlobalExceptionHandler cua nhom (ap dung cho @RestController).
 */
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class WishlistApiController {

    private final WishlistService wishlistService;

    @PostMapping("/wishlist/toggle/{productId:\\d+}")
    public Map<String, Object> toggle(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long productId) {
        WishlistService.ToggleResult r = wishlistService.toggle(me.getId(), productId);
        return Map.of(
                "liked", r.liked(),
                "likeCount", r.likeCount(),
                "message", r.liked() ? "Đã thêm vào danh sách yêu thích" : "Đã bỏ khỏi danh sách yêu thích");
    }

    /** Loi nghiep vu (vd: san pham khong ton tai) -> JSON thay vi trang HTML. */
    @ExceptionHandler(AppException.class)
    public ResponseEntity<Map<String, Object>> handle(AppException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("status", e.getStatus().value(), "message", e.getMessage()));
    }
}
