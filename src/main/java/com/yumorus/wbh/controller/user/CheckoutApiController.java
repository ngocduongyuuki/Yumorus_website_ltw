package com.yumorus.wbh.controller.user;

import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.CheckoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Kiem tra ma giam gia tren trang Thanh toan (AJAX, chi doc - khong danh dau da dung). */
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class CheckoutApiController {

    private final CheckoutService checkoutService;

    @GetMapping("/checkout/api/voucher")
    public Map<String, Object> check(@AuthenticationPrincipal UserPrincipal me,
                                     @RequestParam(name = "items", required = false) List<Long> items,
                                     @RequestParam Long shopId, @RequestParam(required = false) String code) {
        CheckoutService.VoucherCheck r = checkoutService.checkVoucher(me.getId(), items, shopId, code);
        return Map.of("code", r.code(), "discount", r.discount(), "subtotal", r.subtotal(),
                "message", "Áp dụng mã " + r.code() + " thành công");
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<Map<String, Object>> handle(AppException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("status", e.getStatus().value(), "message", e.getMessage()));
    }
}
