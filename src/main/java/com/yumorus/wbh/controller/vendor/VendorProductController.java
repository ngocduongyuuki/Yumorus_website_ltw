package com.yumorus.wbh.controller.vendor;

import com.yumorus.wbh.dto.form.ProductForm;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.CategoryRepository;
import com.yumorus.wbh.service.VendorProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/vendor/products")
@RequiredArgsConstructor
public class VendorProductController {

    private final VendorProductService productService;
    private final CategoryRepository categoryRepository;

    @GetMapping
    public String list(@ModelAttribute(name = "shop", binding = false) Shop shop, @RequestParam(required = false) String q, Model model) {
        model.addAttribute("products", productService.list(shop.getId(), q));
        model.addAttribute("q", q);
        return "vendor/products";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ProductForm());
        return formView(model);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@ModelAttribute(name = "shop", binding = false) Shop shop, @PathVariable Long id, Model model) {
        model.addAttribute("form", ProductForm.from(productService.get(shop.getId(), id)));
        return formView(model);
    }

    @PostMapping("/save")
    public String save(@ModelAttribute(name = "shop", binding = false) Shop shop,
                       @Valid @ModelAttribute("form") ProductForm form, BindingResult result,
                       @RequestParam(value = "image", required = false) MultipartFile image,
                       Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            return formView(model);
        }
        try {
            productService.save(shop, form, image);
        } catch (AppException e) {
            model.addAttribute("error", e.getMessage());
            return formView(model);
        }
        ra.addFlashAttribute("success", form.getId() == null ? "Đã thêm sản phẩm" : "Đã cập nhật sản phẩm");
        return "redirect:/vendor/products";
    }

    @PostMapping("/{id}/delete")
    public String delete(@ModelAttribute(name = "shop", binding = false) Shop shop, @PathVariable Long id, RedirectAttributes ra) {
        try {
            productService.delete(shop.getId(), id);
            ra.addFlashAttribute("success", "Đã xóa sản phẩm");
        } catch (AppException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vendor/products";
    }

    private String formView(Model model) {
        model.addAttribute("categories", categoryRepository.findAll());
        return "vendor/product-form";
    }
}
