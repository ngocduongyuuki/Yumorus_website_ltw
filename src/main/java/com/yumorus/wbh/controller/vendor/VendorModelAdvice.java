package com.yumorus.wbh.controller.vendor;

import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.ShopService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Ap dung cho moi controller trong package vendor:
 *  - Nap shop cua Vendor dang dang nhap vao model ("shop") de dung o layout va handler.
 *  - Loi nghiep vu (AppException) -> hien trang loi than thien.
 */
@ControllerAdvice(basePackageClasses = VendorModelAdvice.class)
@RequiredArgsConstructor
public class VendorModelAdvice {

    private final ShopService shopService;

    @ModelAttribute("shop")
    public Shop currentShop(@AuthenticationPrincipal UserPrincipal me) {
        return me == null ? null : shopService.requireShopOf(me.getId());
    }

    @ExceptionHandler(AppException.class)
    public String handle(AppException e, Model model, HttpServletResponse response) {
        response.setStatus(e.getStatus().value());
        model.addAttribute("error", e.getMessage());
        return "error";
    }
}
