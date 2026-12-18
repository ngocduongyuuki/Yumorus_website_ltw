package com.yumorus.wbh.controller.user;

import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Trang "San pham yeu thich" cua User. */
@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping("/wishlist")
    public String list(@AuthenticationPrincipal UserPrincipal me, Model model) {
        model.addAttribute("pageTitle", "Sản phẩm yêu thích");
        model.addAttribute("products", wishlistService.list(me.getId()));
        return "user/wishlist";
    }

    @PostMapping("/wishlist/{productId:\\d+}/remove")
    public String remove(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long productId, RedirectAttributes ra) {
        wishlistService.remove(me.getId(), productId);
        ra.addFlashAttribute("success", "Đã bỏ sản phẩm khỏi danh sách yêu thích");
        return "redirect:/wishlist";
    }
}
