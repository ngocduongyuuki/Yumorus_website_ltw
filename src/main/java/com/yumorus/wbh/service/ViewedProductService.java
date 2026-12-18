package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.catalog.ProductCardDto;
import com.yumorus.wbh.entity.ViewedProduct;
import com.yumorus.wbh.repository.ProductRepository;
import com.yumorus.wbh.repository.UserRepository;
import com.yumorus.wbh.repository.ViewedProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Tu dong luu & hien thi san pham User da xem (giu toi da 50 san pham gan nhat). */
@Service
@RequiredArgsConstructor
public class ViewedProductService {

    public static final int MAX_HISTORY = 50;

    private final ViewedProductRepository viewedProductRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CatalogService catalogService;

    /** Ghi nhan 1 lan xem: da co thi cap nhat thoi gian + so lan xem, chua co thi them moi. */
    @Transactional
    public void record(Long userId, Long productId) {
        LocalDateTime now = LocalDateTime.now();
        ViewedProduct v = viewedProductRepository.findByUserIdAndProductId(userId, productId)
                .orElseGet(() -> ViewedProduct.builder()
                        .user(userRepository.getReferenceById(userId))
                        .product(productRepository.getReferenceById(productId))
                        .viewCount(0)
                        .build());
        v.setViewedAt(now);
        v.setViewCount(v.getViewCount() + 1);
        viewedProductRepository.save(v);

        // Cat bot lich su cu
        List<Long> ids = viewedProductRepository.findIdsNewestFirst(userId);
        if (ids.size() > MAX_HISTORY) {
            viewedProductRepository.deleteAllByIdInBatch(ids.subList(MAX_HISTORY, ids.size()));
        }
    }

    @Transactional(readOnly = true)
    public List<ProductCardDto> recent(Long userId, int limit, Long excludeProductId) {
        if (userId == null) return List.of();
        List<Long> ids = viewedProductRepository.findRecentProductIds(userId, PageRequest.of(0, limit + 1)).stream()
                .filter(id -> !id.equals(excludeProductId))
                .limit(limit)
                .toList();
        return catalogService.cardsFor(ids);
    }

    @Transactional
    public void remove(Long userId, Long productId) {
        viewedProductRepository.deleteOne(userId, productId);
    }

    @Transactional
    public int clear(Long userId) {
        return viewedProductRepository.deleteAllByUser(userId);
    }
}
