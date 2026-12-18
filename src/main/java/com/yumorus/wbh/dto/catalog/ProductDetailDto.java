package com.yumorus.wbh.dto.catalog;

import lombok.Builder;
import lombok.Getter;

/** Du lieu trang chi tiet san pham. */
@Getter
@Builder
public class ProductDetailDto {

    private final ProductCardDto card;
    private final String description;
    private final String sku;
    private final Long shopId;
    private final String shopName;
    private final String shopLogo;
    private final String shopAddress;
    private final Long categoryId;
    private final String categoryName;

    public Long getId() {
        return card.getId();
    }

    public String getName() {
        return card.getName();
    }

    /** So luong toi da duoc chon (khong vuot ton kho, toi da 10/lan). */
    public int getMaxQuantity() {
        return Math.max(0, Math.min(card.getStock(), com.yumorus.wbh.service.CartService.MAX_PER_ITEM));
    }
}
