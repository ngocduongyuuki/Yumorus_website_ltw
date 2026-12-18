package com.yumorus.wbh.controller.user;

import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.ViewedProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Trang "San pham da xem" cua User. */
@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class ViewedProductController {

    private final ViewedProductService viewedProductService;

    @GetMapping("/viewed")
    public String list(@AuthenticationPrincipal UserPrincipal me, Model model) {
        model.addAttribute("pageTitle", "Sản phẩm đã xem");
        model.addAttribute("products", viewedProductService.recent(me.getId(), ViewedProductService.MAX_HISTORY, null));
        return "user/viewed";
    }

    @PostMapping("/viewed/{productId:\\d+}/remove")
    public String remove(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long productId, RedirectAttributes ra) {
        viewedProductService.remove(me.getId(), productId);
        ra.addFlashAttribute("success", "Đã xóa sản phẩm khỏi lịch sử xem");
        return "redirect:/viewed";
    }

    @PostMapping("/viewed/clear")
    public String clear(@AuthenticationPrincipal UserPrincipal me, RedirectAttributes ra) {
        int n = viewedProductService.clear(me.getId());
        ra.addFlashAttribute("success", "Đã xóa " + n + " sản phẩm khỏi lịch sử xem");
        return "redirect:/viewed";
    }
}
