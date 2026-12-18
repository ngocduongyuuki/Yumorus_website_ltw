package com.yumorus.wbh.controller.guest;

import com.yumorus.wbh.entity.OrderPayment;
import com.yumorus.wbh.service.CheckoutService;
import com.yumorus.wbh.service.VnpayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Nhan ket qua tu VNPAY: ReturnUrl (trinh duyet nguoi mua quay ve) va IPN (may chu VNPAY goi).
 * Khong yeu cau dang nhap; moi ket qua deu duoc kiem tra chu ky HMAC-SHA512 + so tien.
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class VnpayController {

    private final VnpayService vnpayService;
    private final CheckoutService checkoutService;

    @GetMapping("/payment/vnpay/return")
    public String vnpayReturn(@RequestParam Map<String, String> params, Model model, HttpServletResponse response) {
        VnpayService.VerifyResult r = vnpayService.verify(params);
        if (!r.validSignature()) {
            log.warn("VNPAY return: sai chu ky, txnRef={}", r.txnRef());
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            model.addAttribute("error", "Kết quả thanh toán không hợp lệ (sai chữ ký). Vui lòng liên hệ hỗ trợ nếu đã bị trừ tiền.");
            return "error";
        }
        List<OrderPayment> list = checkoutService.applyVnpayResult(r.txnRef(), r.amount(), r.success(),
                r.responseCode(), r.transactionNo());
        if (list.isEmpty()) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            model.addAttribute("error", "Không tìm thấy đơn hàng của giao dịch này");
            return "error";
        }
        return "redirect:/checkout/result/" + r.txnRef();
    }

    /** IPN theo chuan VNPAY: tra JSON RspCode. (Chay tren localhost thi VNPAY khong goi duoc, ReturnUrl van xu ly.) */
    @GetMapping("/payment/vnpay/ipn")
    @ResponseBody
    public Map<String, String> ipn(@RequestParam Map<String, String> params) {
        VnpayService.VerifyResult r = vnpayService.verify(params);
        if (!r.validSignature()) {
            return Map.of("RspCode", "97", "Message", "Invalid signature");
        }
        List<OrderPayment> before = checkoutService.applyVnpayResult(r.txnRef(), r.amount(), r.success(),
                r.responseCode(), r.transactionNo());
        if (before.isEmpty()) {
            return Map.of("RspCode", "01", "Message", "Order not found");
        }
        BigDecimal expected = before.stream().map(p -> p.getOrder().getTotalCost()).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (r.amount() == null || r.amount().compareTo(expected) != 0) {
            return Map.of("RspCode", "04", "Message", "Invalid amount");
        }
        return Map.of("RspCode", "00", "Message", "Confirm Success");
    }
}
