package com.yumorus.wbh.controller.guest;

import com.yumorus.wbh.entity.Role;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Du lieu dung chung cho cac trang Guest/User: so san pham trong gio (hien tren thanh dieu huong). */
@ControllerAdvice(basePackages = {"com.yumorus.wbh.controller.guest", "com.yumorus.wbh.controller.user"})
@RequiredArgsConstructor
public class StorefrontModelAdvice {

    private final CartService cartService;

    @ModelAttribute("cartCount")
    public long cartCount(@AuthenticationPrincipal UserPrincipal me) {
        if (me == null || (me.getRole() != Role.USER && me.getRole() != Role.VENDOR)) {
            return 0;
        }
        try {
            return cartService.summary(me.getId()).lines();
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
