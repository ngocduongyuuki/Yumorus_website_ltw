package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.catalog.ProductCardDto;
import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.entity.Wishlist;
import com.yumorus.wbh.repository.CatalogQueryRepository;
import com.yumorus.wbh.repository.UserRepository;
import com.yumorus.wbh.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Thich / bo thich san pham (luu DB, bang wishlists). */
@Service
@RequiredArgsConstructor
public class WishlistService {

    public static final int MAX_ITEMS = 200;

    private final WishlistRepository wishlistRepository;
    private final UserRepository userRepository;
    private final ProductDetailService productDetailService;
    private final CatalogQueryRepository catalogQueryRepository;
    private final CatalogService catalogService;

    public record ToggleResult(boolean liked, long likeCount) {
    }

    /** Bam tim: chua thich -> thich, da thich -> bo thich. */
    @Transactional
    public ToggleResult toggle(Long userId, Long productId) {
        Product product = productDetailService.requireActiveProduct(productId);
        boolean liked;
        var existing = wishlistRepository.findByUserIdAndProductId(userId, productId);
        if (existing.isPresent()) {
            wishlistRepository.delete(existing.get());
            liked = false;
        } else {
            if (wishlistRepository.findByUserId(userId).size() >= MAX_ITEMS) {
                throw new com.yumorus.wbh.exception.AppException(org.springframework.http.HttpStatus.BAD_REQUEST,
                        "Danh sách yêu thích tối đa " + MAX_ITEMS + " sản phẩm");
            }
            wishlistRepository.save(Wishlist.builder()
                    .user(userRepository.getReferenceById(userId))
                    .product(product)
                    .createdAt(LocalDateTime.now())
                    .build());
            liked = true;
        }
        wishlistRepository.flush();
        long count = catalogQueryRepository.statsFor(List.of(productId)).get(productId).likeCount();
        return new ToggleResult(liked, count);
    }

    @Transactional(readOnly = true)
    public boolean isLiked(Long userId, Long productId) {
        return userId != null && wishlistRepository.findByUserIdAndProductId(userId, productId).isPresent();
    }

    /** Danh sach yeu thich, moi thich gan nhat len dau (chi san pham con ban). */
    @Transactional(readOnly = true)
    public List<ProductCardDto> list(Long userId) {
        List<Long> ids = wishlistRepository.findByUserId(userId).stream()
                .sorted(Comparator.comparing(Wishlist::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(w -> w.getProduct().getId())
                .toList();
        return catalogService.cardsFor(ids);
    }

    @Transactional
    public void remove(Long userId, Long productId) {
        wishlistRepository.findByUserIdAndProductId(userId, productId).ifPresent(wishlistRepository::delete);
    }
}
