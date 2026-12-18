package com.yumorus.wbh.controller.user;

import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.security.UserPrincipal;
import com.yumorus.wbh.service.ReviewMediaService;
import com.yumorus.wbh.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Danh gia & binh luan san pham da mua (text >= 50 ky tu, anh/video). */
@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class ReviewController {

    private final ReviewService reviewService;
    private final ReviewMediaService mediaService;

    @GetMapping("/reviews/new")
    public String form(@AuthenticationPrincipal UserPrincipal me,
                       @RequestParam(required = false) Long orderId,
                       @RequestParam(required = false) Long productId,
                       Model model, RedirectAttributes ra) {
        Product p;
        try {
            p = reviewService.requireReviewable(me.getId(), orderId, productId);
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return orderId != null ? "redirect:/myorders/" + orderId : "redirect:/myorders?tab=DELIVERED";
        }
        model.addAttribute("pageTitle", "Đánh giá sản phẩm");
        model.addAttribute("product", p);
        model.addAttribute("orderId", orderId);
        model.addAttribute("minLength", ReviewService.MIN_LENGTH);
        model.addAttribute("maxLength", ReviewService.MAX_LENGTH);
        model.addAttribute("maxImages", ReviewMediaService.MAX_IMAGES);
        model.addAttribute("mediaReady", mediaService.isConfigured());
        return "user/review-form";
    }

    @PostMapping("/reviews")
    public String create(@AuthenticationPrincipal UserPrincipal me,
                         @RequestParam(required = false) Long orderId,
                         @RequestParam(required = false) Long productId,
                         @RequestParam(required = false) Integer rating,
                         @RequestParam(required = false) String comment,
                         @RequestParam(name = "media", required = false) List<MultipartFile> media,
                         RedirectAttributes ra) {
        try {
            reviewService.create(me.getId(), orderId, productId, rating, comment, media);
            ra.addFlashAttribute("success", "Cảm ơn bạn đã đánh giá sản phẩm!");
            return "redirect:/products/" + productId + "#reviews";
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
            ra.addFlashAttribute("draftComment", comment);
            ra.addFlashAttribute("draftRating", rating);
            return "redirect:/reviews/new?orderId=" + orderId + "&productId=" + productId;
        }
    }
}
