package com.yumorus.wbh.controller.guest;

import com.yumorus.wbh.dto.catalog.ProductDetailDto;
import com.yumorus.wbh.dto.catalog.ReviewDto;
import com.yumorus.wbh.entity.Role;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.CartService;
import com.yumorus.wbh.service.CatalogService;
import com.yumorus.wbh.service.ProductDetailService;
import com.yumorus.wbh.service.ViewedProductService;
import com.yumorus.wbh.service.WishlistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Trang chi tiet san pham (Guest xem duoc; User dang nhap duoc luu "da xem" va bam Thich). */
@Slf4j
@Controller
@RequiredArgsConstructor
public class ProductDetailController {

    private final ProductDetailService productDetailService;
    private final CatalogService catalogService;
    private final WishlistService wishlistService;
    private final ViewedProductService viewedProductService;
    private final CartService cartService;

    @GetMapping("/products/{id:\\d+}")
    public String detail(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal me, Model model) {
        ProductDetailDto product = productDetailService.getDetail(id);
        Long userId = isShopper(me) ? me.getId() : null;

        if (userId != null) {
            try {
                viewedProductService.record(userId, id);
            } catch (Exception e) { // khong de loi ghi lich su xem lam hong trang
                log.warn("Không lưu được sản phẩm đã xem (user {}, sp {}): {}", userId, id, e.getMessage());
            }
        }

        Page<ReviewDto> reviews = productDetailService.reviews(id, 0);
        model.addAttribute("pageTitle", product.getName());
        model.addAttribute("product", product);
        model.addAttribute("liked", wishlistService.isLiked(userId, id));
        int inCart = cartService.quantityInCart(userId, id);
        model.addAttribute("inCart", inCart);
        model.addAttribute("canAdd", Math.max(0, product.getMaxQuantity() - inCart));
        model.addAttribute("reviews", reviews);
        model.addAttribute("breakdown", productDetailService.ratingBreakdown(id));
        model.addAttribute("related", catalogService.related(product.getCategoryId(), id, 8));
        model.addAttribute("recentlyViewed", viewedProductService.recent(userId, 8, id));
        return "guest/product-detail";
    }

    /** Lazy loading danh gia (HTML fragment). */
    @GetMapping("/products/{id:\\d+}/reviews")
    public String moreReviews(@PathVariable Long id, @RequestParam(defaultValue = "1") int page, Model model) {
        productDetailService.requireActiveProduct(id);
        Page<ReviewDto> reviews = productDetailService.reviews(id, page);
        model.addAttribute("items", reviews.getContent());
        model.addAttribute("hasNext", reviews.hasNext());
        return "guest/product-detail :: reviewItems";
    }

    /** Chi USER/VENDOR (khach mua hang) moi co lich su xem & yeu thich. */
    static boolean isShopper(UserPrincipal me) {
        return me != null && (me.getRole() == Role.USER || me.getRole() == Role.VENDOR);
    }
}
