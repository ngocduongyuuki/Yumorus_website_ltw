package com.yumorus.wbh.controller.vendor;

import com.yumorus.wbh.entity.OrderStatus;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.service.VendorOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Quan ly don hang Shop theo 7 trang thai. */
@Controller
@RequestMapping("/vendor/orders")
@RequiredArgsConstructor
public class VendorOrderController {

    private final VendorOrderService orderService;

    @GetMapping
    public String list(@ModelAttribute(name = "shop", binding = false) Shop shop,
                       @RequestParam(required = false) OrderStatus status, Model model) {
        model.addAttribute("orders", orderService.list(shop.getId(), status));
        model.addAttribute("counts", orderService.countByStatus(shop.getId()));
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("currentStatus", status);
        return "vendor/orders";
    }

    @GetMapping("/{id}")
    public String detail(@ModelAttribute(name = "shop", binding = false) Shop shop, @PathVariable Long id, Model model) {
        var order = orderService.get(shop.getId(), id);
        model.addAttribute("order", order);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("actions", VendorOrderService.VENDOR_TRANSITIONS.getOrDefault(order.getOrderStatus(), List.of()));
        return "vendor/order-detail";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@ModelAttribute(name = "shop", binding = false) Shop shop, @PathVariable Long id,
                               @RequestParam OrderStatus status,
                               @RequestParam(required = false) String cancelReason, RedirectAttributes ra) {
        try {
            orderService.updateStatus(shop.getId(), id, status, cancelReason);
            ra.addFlashAttribute("success", "Đã chuyển đơn #" + id + " sang \"" + status.getLabel() + "\"");
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vendor/orders/" + id;
    }
}
