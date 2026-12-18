package com.yumorus.wbh.controller.vendor;

import com.yumorus.wbh.dto.form.ShopForm;
import com.yumorus.wbh.entity.OrderStatus;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.ShopService;
import com.yumorus.wbh.service.VendorStatsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Tong quan + thong ke doanh thu Shop, cai dat trang chu Shop. */
@Controller
@RequestMapping("/vendor")
@RequiredArgsConstructor
public class VendorDashboardController {

    private final VendorStatsService statsService;
    private final ShopService shopService;

    @GetMapping
    public String dashboard(@ModelAttribute(name = "shop", binding = false) Shop shop,
                            @RequestParam(defaultValue = "6") int months, Model model) {
        int range = (months == 12) ? 12 : 6;
        model.addAttribute("stats", statsService.dashboard(shop.getId(), range));
        model.addAttribute("months", range);
        model.addAttribute("statuses", OrderStatus.values());
        return "vendor/dashboard";
    }

    @GetMapping("/shop")
    public String shopSettings(@ModelAttribute(name = "shop", binding = false) Shop shop, Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", ShopForm.from(shop));
        }
        return "vendor/shop-settings";
    }

    @PostMapping("/shop")
    public String updateShop(@AuthenticationPrincipal UserPrincipal me,
                             @Valid @ModelAttribute("form") ShopForm form, BindingResult result,
                             @RequestParam(value = "logo", required = false) MultipartFile logo,
                             @RequestParam(value = "banner", required = false) MultipartFile banner,
                             Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            return "vendor/shop-settings";
        }
        try {
            shopService.update(me.getId(), form, logo, banner);
        } catch (AppException e) {
            model.addAttribute("error", e.getMessage());
            return "vendor/shop-settings";
        }
        ra.addFlashAttribute("success", "Đã cập nhật trang shop");
        return "redirect:/vendor/shop";
    }
}
