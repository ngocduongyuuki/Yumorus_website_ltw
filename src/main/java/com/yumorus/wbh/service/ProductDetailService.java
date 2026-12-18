package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.catalog.ProductDetailDto;
import com.yumorus.wbh.dto.catalog.ReviewDto;
import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.entity.ShopStatus;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.CatalogQueryRepository;
import com.yumorus.wbh.repository.CatalogQueryRepository.ProductStats;
import com.yumorus.wbh.repository.ReviewQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Nghiep vu trang chi tiet san pham. */
@Service
@RequiredArgsConstructor
public class ProductDetailService {

    public static final int REVIEW_PAGE_SIZE = 5;

    private final CatalogQueryRepository catalogQueryRepository;
    private final ReviewQueryRepository reviewQueryRepository;

    /** San pham dang ban (shop hoat dong); nguoc lai 404. */
    @Transactional(readOnly = true)
    public ProductDetailDto getDetail(Long productId) {
        Product p = requireActiveProduct(productId);
        ProductStats st = catalogQueryRepository.statsFor(List.of(productId))
                .getOrDefault(productId, ProductStats.empty(productId));
        return ProductDetailDto.builder()
                .card(CatalogService.toCard(p, st))
                .description(p.getDescription())
                .sku(p.getSku())
                .shopId(p.getShop().getId())
                .shopName(p.getShop().getName())
                .shopLogo(p.getShop().getLogoUrl())
                .shopAddress(p.getShop().getAddress())
                .categoryId(p.getCategory().getId())
                .categoryName(p.getCategory().getName())
                .build();
    }

    @Transactional(readOnly = true)
    public Product requireActiveProduct(Long productId) {
        if (productId == null || productId <= 0) {
            throw new AppException(HttpStatus.NOT_FOUND, "Sản phẩm không tồn tại");
        }
        List<Product> list = catalogQueryRepository.loadProducts(List.of(productId));
        if (list.isEmpty() || list.get(0).getShop().getStatus() != ShopStatus.ACTIVE) {
            throw new AppException(HttpStatus.NOT_FOUND, "Sản phẩm không tồn tại hoặc đã ngừng kinh doanh");
        }
        return list.get(0);
    }

    @Transactional(readOnly = true)
    public Page<ReviewDto> reviews(Long productId, int page) {
        int p = Math.max(0, Math.min(page, 10_000));
        return reviewQueryRepository
                .findByProductIdOrderByCreatedAtDescIdDesc(productId, PageRequest.of(p, REVIEW_PAGE_SIZE))
                .map(ReviewDto::new);
    }

    /** So danh gia theo tung muc sao 5 -> 1. */
    @Transactional(readOnly = true)
    public Map<Integer, Long> ratingBreakdown(Long productId) {
        Map<Integer, Long> map = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) map.put(s, 0L);
        for (Object[] row : reviewQueryRepository.countByRating(productId)) {
            Integer star = (Integer) row[0];
            if (star != null && map.containsKey(star)) map.put(star, ((Number) row[1]).longValue());
        }
        return map;
    }
}
