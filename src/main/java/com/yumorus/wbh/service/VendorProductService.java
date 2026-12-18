package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.form.ProductForm;
import com.yumorus.wbh.entity.Category;
import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.CategoryRepository;
import com.yumorus.wbh.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Vendor quan ly san pham cua shop minh (chi thao tac duoc tren san pham thuoc shop). */
@Service
@RequiredArgsConstructor
public class VendorProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ImageService imageService;

    @Transactional(readOnly = true)
    public List<Product> list(Long shopId, String keyword) {
        List<Product> products = StringUtils.hasText(keyword)
                ? productRepository.findByShopIdAndNameContainingIgnoreCaseOrderByDateCreatedDesc(shopId, keyword.trim())
                : productRepository.findByShopIdOrderByDateCreatedDesc(shopId);
        products.forEach(p -> p.getCategory().getName()); // nap danh muc cho view
        return products;
    }

    @Transactional(readOnly = true)
    public Product get(Long shopId, Long productId) {
        return productRepository.findByIdAndShopId(productId, shopId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong shop của bạn"));
    }

    @Transactional
    public Product save(Shop shop, ProductForm form, MultipartFile image) {
        Product product = form.getId() == null ? new Product() : get(shop.getId(), form.getId());
        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "Danh mục không tồn tại"));

        product.setShop(shop);
        product.setCategory(category);
        product.setName(form.getName().trim());
        product.setSku(StringUtils.hasText(form.getSku()) ? form.getSku().trim() : null);
        product.setPrice(form.getPrice());
        product.setDiscount(form.getDiscount());
        product.setQuantity(form.getQuantity());
        product.setStockQuantity(form.getQuantity());
        product.setDescription(form.getDescription());

        String uploaded = imageService.uploadIfPresent(image, "yumorus/products");
        if (uploaded != null) {
            product.setImageLocation(uploaded);
        } else if (StringUtils.hasText(form.getImageLocation())) {
            product.setImageLocation(form.getImageLocation().trim());
        }
        return productRepository.save(product);
    }

    @Transactional
    public void delete(Long shopId, Long productId) {
        Product product = get(shopId, productId);
        try {
            productRepository.delete(product);
            productRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new AppException(HttpStatus.CONFLICT,
                    "Sản phẩm đã phát sinh đơn hàng nên không thể xóa. Hãy đặt số lượng về 0 để ngừng bán.");
        }
    }
}
