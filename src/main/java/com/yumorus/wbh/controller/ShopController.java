package com.yumorus.wbh.controller;

import com.yumorus.wbh.dto.form.ShopForm;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.entity.User;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.ProductRepository;
import com.yumorus.wbh.security.AuthenticationRefresher;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.ShopService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Dang ky mo Shop (USER -> VENDOR) va trang chu cong khai cua Shop. */
@Controller
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;
    private final ProductRepository productRepository;
    private final AuthenticationRefresher authenticationRefresher;

    @GetMapping("/vendor/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new ShopForm());
        return "vendor/register-shop";
    }

    @PostMapping("/vendor/register")
    public String register(@AuthenticationPrincipal UserPrincipal me,
                           @Valid @ModelAttribute("form") ShopForm form, BindingResult result,
                           @RequestParam(value = "logo", required = false) MultipartFile logo,
                           Model model, RedirectAttributes ra,
                           HttpServletRequest request, HttpServletResponse response) {
        if (result.hasErrors()) {
            return "vendor/register-shop";
        }
        try {
            User user = shopService.register(me.getId(), form, logo);
            authenticationRefresher.refresh(user, request, response); // nhan quyen VENDOR ngay
        } catch (AppException e) {
            model.addAttribute("error", e.getMessage());
            return "vendor/register-shop";
        }
        ra.addFlashAttribute("success", "Chúc mừng! Shop của bạn đã được mở. Hãy thêm sản phẩm đầu tiên.");
        return "redirect:/vendor";
    }

    /** Trang chu cong khai cua shop. */
    @GetMapping("/shops/{id}")
    public String shopHome(@PathVariable Long id, Model model) {
        Shop shop = shopService.getActiveShop(id);
        model.addAttribute("shop", shop);
        model.addAttribute("products", productRepository.findByShopIdOrderByDateCreatedDesc(id));
        return "shop/home";
    }
}
