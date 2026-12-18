package com.yumorus.wbh.controller.guest;

import com.yumorus.wbh.dto.catalog.ProductCardDto;
import com.yumorus.wbh.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Trang chu Guest: san pham da ban tren 10 (sold > 10) cua cac shop, sap xep giam dan.
 * Dat tai /home de khong sua HomeController ("/") goc cua nhom truong.
 */
@Controller
@RequiredArgsConstructor
public class GuestHomeController {

    private final CatalogService catalogService;

    @GetMapping("/home")
    public String home(Model model) {
        Page<ProductCardDto> best = catalogService.bestSellersOverTen(0, CatalogService.PAGE_SIZE);
        model.addAttribute("pageTitle", "Trang chủ");
        model.addAttribute("bestSellers", best);
        model.addAttribute("categoryTiles", catalogService.categoryTiles());
        model.addAttribute("categories", catalogService.categories());
        model.addAttribute("brands", CatalogService.BRANDS);
        return "guest/home";
    }

    /** Lazy loading: tra ve them 1 trang the san pham (HTML fragment) cho nut "Xem thêm". */
    @GetMapping("/home/best-sellers")
    public String moreBestSellers(@RequestParam(defaultValue = "1") int page, Model model) {
        int safePage = Math.max(0, Math.min(page, 500));
        Page<ProductCardDto> best = catalogService.bestSellersOverTen(safePage, CatalogService.PAGE_SIZE);
        model.addAttribute("items", best.getContent());
        model.addAttribute("hasNext", best.hasNext());
        return "guest/home :: bestSellerItems";
    }
}
