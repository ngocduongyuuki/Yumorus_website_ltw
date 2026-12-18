package com.yumorus.wbh.controller.vendor;

import com.yumorus.wbh.dto.form.VoucherForm;
import com.yumorus.wbh.entity.DiscountType;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.service.VoucherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Tao va quan ly khuyen mai / voucher cua Shop. */
@Controller
@RequestMapping("/vendor/vouchers")
@RequiredArgsConstructor
public class VendorVoucherController {

    private final VoucherService voucherService;

    @GetMapping
    public String list(@ModelAttribute(name = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("vouchers", voucherService.list(shop.getId()));
        return "vendor/vouchers";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        VoucherForm form = new VoucherForm();
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
        form.setStartDate(now);
        form.setEndDate(now.plusDays(30));
        model.addAttribute("form", form);
        return formView(model);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@ModelAttribute(name = "shop", binding = false) Shop shop, @PathVariable Long id, Model model) {
        model.addAttribute("form", VoucherForm.from(voucherService.get(shop.getId(), id)));
        return formView(model);
    }

    @PostMapping("/save")
    public String save(@ModelAttribute(name = "shop", binding = false) Shop shop,
                       @Valid @ModelAttribute("form") VoucherForm form, BindingResult result,
                       Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            return formView(model);
        }
        try {
            voucherService.save(shop, form);
        } catch (AppException e) {
            model.addAttribute("error", e.getMessage());
            return formView(model);
        }
        ra.addFlashAttribute("success", form.getId() == null ? "Đã tạo voucher" : "Đã cập nhật voucher");
        return "redirect:/vendor/vouchers";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@ModelAttribute(name = "shop", binding = false) Shop shop, @PathVariable Long id, RedirectAttributes ra) {
        voucherService.toggle(shop.getId(), id);
        ra.addFlashAttribute("success", "Đã cập nhật trạng thái voucher");
        return "redirect:/vendor/vouchers";
    }

    @PostMapping("/{id}/delete")
    public String delete(@ModelAttribute(name = "shop", binding = false) Shop shop, @PathVariable Long id, RedirectAttributes ra) {
        try {
            voucherService.delete(shop.getId(), id);
            ra.addFlashAttribute("success", "Đã xóa voucher");
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vendor/vouchers";
    }

    private String formView(Model model) {
        model.addAttribute("discountTypes", DiscountType.values());
        return "vendor/voucher-form";
    }
}
