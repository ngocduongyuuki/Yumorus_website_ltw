package com.yumorus.wbh.controller.user;

import com.yumorus.wbh.dto.order.OrderTab;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.CheckoutService;
import com.yumorus.wbh.service.OrderHistoryService;
import com.yumorus.wbh.service.ReviewMediaService;
import com.yumorus.wbh.service.VnpayService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** "Don mua": lich su mua hang theo 6 trang thai, chi tiet, huy don, tra hang - hoan tien, thanh toan lai VNPAY. */
@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class OrderHistoryController {

    private final OrderHistoryService orderHistoryService;
    private final CheckoutService checkoutService;
    private final VnpayService vnpayService;

    @GetMapping("/myorders")
    public String list(@AuthenticationPrincipal UserPrincipal me,
                       @RequestParam(required = false) String tab,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        OrderTab t = OrderTab.parse(tab);
        model.addAttribute("pageTitle", "Đơn mua");
        model.addAttribute("tab", t);
        model.addAttribute("tabs", OrderTab.values());
        var orders = orderHistoryService.list(me.getId(), t, page);
        model.addAttribute("orders", orders);
        model.addAttribute("awaitingReview", orderHistoryService.ordersAwaitingReview(me.getId(), orders.getContent()));
        model.addAttribute("counts", orderHistoryService.counts(me.getId()));
        model.addAttribute("baseUrl", "/myorders?tab=" + t.name());
        return "user/orders";
    }

    @GetMapping("/myorders/{id:\\d+}")
    public String detail(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, Model model) {
        OrderHistoryService.OrderView view = orderHistoryService.detail(me.getId(), id);
        model.addAttribute("pageTitle", "Đơn hàng #" + id);
        model.addAttribute("v", view);
        model.addAttribute("reviewed", orderHistoryService.reviewedProductIds(me.getId(), view.order()));
        model.addAttribute("cancelReasons", OrderHistoryService.CANCEL_REASONS);
        model.addAttribute("returnReasons", OrderHistoryService.RETURN_REASONS);
        model.addAttribute("returnDays", OrderHistoryService.RETURN_DAYS);
        model.addAttribute("maxImages", ReviewMediaService.MAX_IMAGES);
        model.addAttribute("vnpayReady", vnpayService.isConfigured());
        return "user/order-detail";
    }

    @PostMapping("/myorders/{id:\\d+}/cancel")
    public String cancel(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                         @RequestParam(required = false) String reason,
                         @RequestParam(required = false) String otherReason, RedirectAttributes ra) {
        try {
            orderHistoryService.cancel(me.getId(), id, reason, otherReason);
            ra.addFlashAttribute("success", "Đã hủy đơn hàng #" + id + ". Sản phẩm đã được hoàn lại kho.");
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/myorders/" + id;
    }

    @PostMapping("/myorders/{id:\\d+}/return")
    public String requestReturn(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                                @RequestParam(required = false) String reason,
                                @RequestParam(required = false) String description,
                                @RequestParam(name = "evidence", required = false) List<MultipartFile> evidence,
                                RedirectAttributes ra) {
        try {
            orderHistoryService.requestReturn(me.getId(), id, reason, description, evidence);
            ra.addFlashAttribute("success", "Đã gửi yêu cầu trả hàng - hoàn tiền. Shop sẽ phản hồi sớm.");
            return "redirect:/myorders/" + id;
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
            ra.addFlashAttribute("openReturn", true);
            return "redirect:/myorders/" + id;
        }
    }

    @PostMapping("/myorders/{id:\\d+}/repay")
    public String repay(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                        HttpServletRequest request, RedirectAttributes ra) {
        try {
            CheckoutService.PlaceResult r = checkoutService.prepareRepay(me.getId(), id, vnpayService.isConfigured());
            return "redirect:" + vnpayService.buildPaymentUrl(r.txnRef(), r.total(),
                    "Thanh toan don hang YUMORUS " + r.txnRef(), request);
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/myorders/" + id;
        }
    }
}
