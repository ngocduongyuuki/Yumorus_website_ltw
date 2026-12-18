package com.yumorus.wbh.dto.catalog;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/** Du lieu hien thi 1 the san pham (kem thong ke da ban, danh gia, luot thich). */
@Getter
@Builder
@AllArgsConstructor
public class ProductCardDto {

    private final Long id;
    private final String name;
    private final String imageUrl;
    private final BigDecimal price;
    private final BigDecimal finalPrice;
    private final int discount;
    private final int stock;
    private final Long shopId;
    private final String shopName;
    private final Long categoryId;
    private final String categoryName;
    private final long sold;
    private final double rating;
    private final long reviewCount;
    private final long likeCount;

    public boolean isOnSale() {
        return discount > 0;
    }

    public boolean isOutOfStock() {
        return stock <= 0;
    }

    /** So sao day (lam tron 0.5). */
    public int getFullStars() {
        return (int) Math.floor(Math.round(rating * 2) / 2.0);
    }

    public boolean isHalfStar() {
        return Math.round(rating * 2) % 2 == 1;
    }

    public String getRatingText() {
        return String.format(java.util.Locale.US, "%.1f", rating);
    }

    /** Vd: 950, 1,2k, 15k. */
    public String getSoldLabel() {
        if (sold < 1000) return String.valueOf(sold);
        double k = sold / 1000.0;
        String s = k < 10 ? String.format(java.util.Locale.US, "%.1f", k) : String.valueOf((long) k);
        return s.replace('.', ',').replace(",0", "") + "k";
    }
}
