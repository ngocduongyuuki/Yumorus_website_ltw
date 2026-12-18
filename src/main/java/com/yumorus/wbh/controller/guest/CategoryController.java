package com.yumorus.wbh.controller.guest;

import com.yumorus.wbh.dto.catalog.ProductCardDto;
import com.yumorus.wbh.dto.catalog.ProductSort;
import com.yumorus.wbh.entity.Category;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Trang san pham theo danh muc: 20 san pham Moi nhat / Ban chay / Danh gia / Yeu thich nhat,
 * phan trang 10 san pham/trang. /categories = tat ca danh muc.
 */
@Controller
@RequiredArgsConstructor
public class CategoryController {

    private final CatalogService catalogService;

    @GetMapping("/categories")
    public String all(@RequestParam(defaultValue = "NEWEST") String tab,
                      @RequestParam(defaultValue = "0") int page, Model model) {
        return render(null, tab, page, model);
    }

    @GetMapping("/categories/{id:\\d+}")
    public String byCategory(@PathVariable Long id, @RequestParam(defaultValue = "NEWEST") String tab,
                             @RequestParam(defaultValue = "0") int page, Model model) {
        return render(id, tab, page, model);
    }

    private String render(Long categoryId, String tabParam, int page, Model model) {
        List<Category> categories = catalogService.categories();
        Category current = null;
        if (categoryId != null) {
            current = categories.stream().filter(c -> c.getId().equals(categoryId)).findFirst()
                    .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Danh mục không tồn tại"));
        }
        ProductSort tab = parseTab(tabParam);
        Page<ProductCardDto> products = catalogService.top20(categoryId, tab, page);

        String base = categoryId == null ? "/categories" : "/categories/" + categoryId;
        model.addAttribute("pageTitle", current != null ? current.getName() : "Danh mục sản phẩm");
        model.addAttribute("categories", categories);
        model.addAttribute("current", current);
        model.addAttribute("tabs", CatalogService.TOP_TABS);
        model.addAttribute("tab", tab);
        model.addAttribute("products", products);
        model.addAttribute("basePath", base);
        model.addAttribute("baseUrl", base + "?tab=" + tab.name());
        model.addAttribute("topLimit", CatalogService.TOP_LIMIT);
        return "guest/category";
    }

    private static ProductSort parseTab(String tab) {
        try {
            ProductSort s = ProductSort.valueOf(tab.trim().toUpperCase());
            return CatalogService.TOP_TABS.contains(s) ? s : ProductSort.NEWEST;
        } catch (IllegalArgumentException | NullPointerException e) {
            return ProductSort.NEWEST;
        }
    }
}
