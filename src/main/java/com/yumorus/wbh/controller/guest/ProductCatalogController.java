package com.yumorus.wbh.controller.guest;

import com.yumorus.wbh.dto.catalog.ProductCardDto;
import com.yumorus.wbh.dto.catalog.ProductFilter;
import com.yumorus.wbh.dto.catalog.ProductSort;
import com.yumorus.wbh.entity.Category;
import com.yumorus.wbh.service.CatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Trang danh sach san pham: tim kiem & loc da tieu chi (Guest + User). */
@Controller
@RequiredArgsConstructor
public class ProductCatalogController {

    private final CatalogService catalogService;

    @InitBinder("filter")
    void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("minSold");
    }

    @GetMapping("/products")
    public String list(@Valid @ModelAttribute("filter") ProductFilter filter, BindingResult result, Model model) {
        if (result.hasErrors()) {
            Set<String> messages = new LinkedHashSet<>();
            for (FieldError fe : result.getFieldErrors()) {
                messages.add(fe.isBindingFailure() ? "Giá trị lọc \"" + fe.getField() + "\" không hợp lệ, đã bỏ qua."
                        : fe.getDefaultMessage());
                resetField(filter, fe.getField());
            }
            model.addAttribute("filterErrors", messages);
        }

        Page<ProductCardDto> page = catalogService.search(filter, CatalogService.PAGE_SIZE);
        List<Category> categories = catalogService.categories();

        model.addAttribute("pageTitle", filter.getSearchTrimmed() != null
                ? "Tìm kiếm: " + filter.getSearchTrimmed() : "Tất cả sản phẩm");
        model.addAttribute("products", page);
        model.addAttribute("categories", categories);
        model.addAttribute("brands", CatalogService.BRANDS);
        model.addAttribute("sorts", ProductSort.values());
        model.addAttribute("baseUrl", filter.toUrl("/products"));
        model.addAttribute("activeCategory", categories.stream()
                .filter(c -> c.getId().equals(filter.getCategory())).findFirst().orElse(null));
        return "guest/products";
    }

    /** Bo qua tieu chi nhap sai thay vi bao loi ca trang. */
    private static void resetField(ProductFilter f, String field) {
        switch (field) {
            case "search" -> f.setSearch(null);
            case "category" -> f.setCategory(null);
            case "shop" -> f.setShop(null);
            case "brand" -> f.setBrand(null);
            case "minPrice" -> f.setMinPrice(null);
            case "maxPrice" -> f.setMaxPrice(null);
            case "rating" -> f.setRating(null);
            case "sort" -> f.setSort(ProductSort.NEWEST);
            case "page" -> f.setPage(0);
            default -> {
            }
        }
    }
}
