package com.yumorus.wbh.controller.admin;

import com.yumorus.wbh.dto.form.ShippingCarrierForm;
import com.yumorus.wbh.dto.form.ShippingDiscountForm;
import com.yumorus.wbh.entity.OrderStatus;
import com.yumorus.wbh.entity.ShippingCarrier;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.service.AdminShippingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/shipping")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminShippingController {

    private final AdminShippingService adminShippingService;

    @GetMapping
    public String index(@RequestParam(value = "status", required = false) OrderStatus status, Model model) {
        List<User> shippers = adminShippingService.findShippers();
        model.addAttribute("carriers", adminShippingService.findAllCarriers());
        model.addAttribute("discountForm", adminShippingService.getPlatformDiscount());
        model.addAttribute("shippers", shippers);
        model.addAttribute("shipperLabels", adminShippingService.buildShipperLabelMap(shippers));
        model.addAttribute("orders", adminShippingService.findOrdersForDispatch(status));
        model.addAttribute("orderStatuses", OrderStatus.values());
        model.addAttribute("selectedStatus", status);
        return "admin/shipping/index";
    }

    @GetMapping("/carriers/new")
    public String newCarrierForm(Model model) {
        model.addAttribute("carrierForm", new ShippingCarrierForm());
        model.addAttribute("isEdit", false);
        return "admin/shipping/form";
    }

    @PostMapping("/carriers")
    public String createCarrier(@Valid @ModelAttribute("carrierForm") ShippingCarrierForm form,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "admin/shipping/form";
        }
        ShippingCarrier saved = adminShippingService.createCarrier(form);
        ra.addFlashAttribute("successMessage", "Đã thêm nhà vận chuyển: " + saved.getName());
        return "redirect:/admin/shipping";
    }

    @GetMapping("/carriers/{id}/edit")
    public String editCarrierForm(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            ShippingCarrier carrier = adminShippingService.findCarrierById(id);
            model.addAttribute("carrierForm", ShippingCarrierForm.from(carrier));
            model.addAttribute("isEdit", true);
            return "admin/shipping/form";
        } catch (AppException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/shipping";
        }
    }

    @PostMapping("/carriers/{id}")
    public String updateCarrier(@PathVariable Long id,
                                @Valid @ModelAttribute("carrierForm") ShippingCarrierForm form,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            form.setId(id);
            model.addAttribute("isEdit", true);
            return "admin/shipping/form";
        }
        try {
            ShippingCarrier saved = adminShippingService.updateCarrier(id, form);
            ra.addFlashAttribute("successMessage", "Đã cập nhật nhà vận chuyển: " + saved.getName());
        } catch (AppException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/shipping";
    }

    @PostMapping("/carriers/{id}/toggle")
    public String toggleCarrier(@PathVariable Long id, RedirectAttributes ra) {
        try {
            ShippingCarrier saved = adminShippingService.toggleActive(id);
            ra.addFlashAttribute("successMessage",
                    "Đã " + (saved.isActive() ? "kích hoạt" : "ẩn") + " nhà vận chuyển: " + saved.getName());
        } catch (AppException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/shipping";
    }

    @PostMapping("/carriers/{id}/delete")
    public String deleteCarrier(@PathVariable Long id, RedirectAttributes ra) {
        try {
            adminShippingService.deleteCarrier(id);
            ra.addFlashAttribute("successMessage", "Đã xóa nhà vận chuyển #" + id);
        } catch (AppException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/shipping";
    }

    @PostMapping("/discount")
    public String updateDiscount(@Valid @ModelAttribute("discountForm") ShippingDiscountForm form,
                                 BindingResult bindingResult,
                                 RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            String msg = bindingResult.getAllErrors().isEmpty()
                    ? "Cấu hình giảm phí ship không hợp lệ"
                    : bindingResult.getAllErrors().get(0).getDefaultMessage();
            ra.addFlashAttribute("errorMessage", msg);
            return "redirect:/admin/shipping";
        }
        adminShippingService.updatePlatformDiscount(form);
        ra.addFlashAttribute("successMessage", "Đã cập nhật chính sách giảm phí ship toàn sàn");
        return "redirect:/admin/shipping";
    }

    @PostMapping("/orders/{orderId}/assign-shipper")
    public String assignShipper(@PathVariable Long orderId,
                                @RequestParam(value = "shipperId", required = false) Long shipperId,
                                RedirectAttributes ra) {
        try {
            adminShippingService.assignShipper(orderId, shipperId);
            ra.addFlashAttribute("successMessage", "Đã phân công Shipper cho đơn hàng #" + orderId);
        } catch (AppException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/shipping";
    }
}