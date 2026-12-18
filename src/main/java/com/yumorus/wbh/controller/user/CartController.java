package com.yumorus.wbh.controller.user;

import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Gio hang cua User: xem (nhom theo shop), them, sua so luong, xoa.
 * Moi thao tac la form POST (co CSRF) -> redirect kem thong bao (PRG), khong mat du lieu khi F5.
 */
@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class CartController {

    private final CartService cartService;

    @GetMapping("/cart")
    public String view(@AuthenticationPrincipal UserPrincipal me, Model model) {
        model.addAttribute("pageTitle", "Giỏ hàng");
        model.addAttribute("cart", cartService.view(me.getId()));
        model.addAttribute("maxPerItem", CartService.MAX_PER_ITEM);
        return "user/cart";
    }

    /** Them vao gio tu trang chi tiet. buyNow=true -> chuyen thang toi gio hang. */
    @PostMapping("/cart/add")
    public String add(@AuthenticationPrincipal UserPrincipal me,
                      @RequestParam(required = false) Long productId,
                      @RequestParam(required = false) String quantity,
                      @RequestParam(defaultValue = "false") boolean buyNow,
                      RedirectAttributes ra) {
        String back = productId != null && productId > 0 ? "redirect:/products/" + productId : "redirect:/products";
        try {
            int total = cartService.add(me.getId(), productId, parseQuantity(quantity));
            if (buyNow) {
                return "redirect:/cart";
            }
            ra.addFlashAttribute("success", "Đã thêm vào giỏ hàng (trong giỏ: " + total + " sản phẩm này).");
            ra.addFlashAttribute("addedToCart", true);
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
            if (e.getStatus() == HttpStatus.NOT_FOUND) {
                return "redirect:/products";
            }
        }
        return back;
    }

    /** Neu bi chuyen sang dang nhap khi dang bam "Them vao gio", sau dang nhap quay ve day (GET) -> ve gio. */
    @GetMapping("/cart/add")
    public String addRedirect(@RequestParam(required = false) Long productId) {
        return productId != null && productId > 0 ? "redirect:/products/" + productId : "redirect:/cart";
    }

    @PostMapping("/cart/items/{itemId:\\d+}/update")
    public String update(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long itemId,
                         @RequestParam(required = false) String quantity, RedirectAttributes ra) {
        try {
            cartService.updateQuantity(me.getId(), itemId, parseQuantity(quantity));
            ra.addFlashAttribute("success", "Đã cập nhật số lượng");
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/items/{itemId:\\d+}/remove")
    public String remove(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long itemId, RedirectAttributes ra) {
        try {
            cartService.remove(me.getId(), itemId);
            ra.addFlashAttribute("success", "Đã xóa sản phẩm khỏi giỏ hàng");
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/shops/{shopId:\\d+}/remove")
    public String removeShop(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long shopId, RedirectAttributes ra) {
        int n = cartService.removeShop(me.getId(), shopId);
        ra.addFlashAttribute("success", "Đã xóa " + n + " sản phẩm của shop khỏi giỏ hàng");
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove-unavailable")
    public String removeUnavailable(@AuthenticationPrincipal UserPrincipal me, RedirectAttributes ra) {
        int n = cartService.removeUnavailable(me.getId());
        ra.addFlashAttribute("success", n > 0 ? "Đã xóa " + n + " sản phẩm hết hàng" : "Không có sản phẩm hết hàng");
        return "redirect:/cart";
    }

    /** So luong tu form: chuoi rong / khong phai so nguyen -> bao loi than thien thay vi trang loi 400. */
    static Integer parseQuantity(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Số lượng phải là số nguyên từ 1 trở lên");
        }
    }

    @PostMapping("/cart/clear")
    public String clear(@AuthenticationPrincipal UserPrincipal me, RedirectAttributes ra) {
        cartService.clear(me.getId());
        ra.addFlashAttribute("success", "Đã xóa toàn bộ giỏ hàng");
        return "redirect:/cart";
    }
}
