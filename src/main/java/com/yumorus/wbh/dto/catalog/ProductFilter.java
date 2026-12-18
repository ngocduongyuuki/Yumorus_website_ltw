package com.yumorus.wbh.dto.catalog;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;

/**
 * Bo loc tim kiem san pham da tieu chi (bind tu query string cua /products).
 * minSold chi duoc dat noi bo (vd: trang chu Guest = da ban > 10), khong bind tu request.
 */
@Data
public class ProductFilter {

    @Size(max = 100, message = "Từ khóa tìm kiếm tối đa 100 ký tự")
    private String search;

    @Min(value = 1, message = "Danh mục không hợp lệ")
    private Long category;

    @Min(value = 1, message = "Shop không hợp lệ")
    private Long shop;

    @Size(max = 50, message = "Thương hiệu không hợp lệ")
    private String brand;

    @PositiveOrZero(message = "Giá từ phải lớn hơn hoặc bằng 0")
    @DecimalMax(value = "1000000000", message = "Giá từ quá lớn")
    private BigDecimal minPrice;

    @PositiveOrZero(message = "Giá đến phải lớn hơn hoặc bằng 0")
    @DecimalMax(value = "1000000000", message = "Giá đến quá lớn")
    private BigDecimal maxPrice;

    @Min(value = 1, message = "Số sao tối thiểu từ 1 đến 5")
    @Max(value = 5, message = "Số sao tối thiểu từ 1 đến 5")
    private Integer rating;

    private boolean inStock;

    private boolean onSale;

    private ProductSort sort = ProductSort.NEWEST;

    @Min(value = 0, message = "Trang không hợp lệ")
    private int page;

    /** Noi bo: so luong da ban toi thieu. */
    private Long minSold;

    public String getSearchTrimmed() {
        return StringUtils.hasText(search) ? search.trim() : null;
    }

    public boolean hasAnyCriteria() {
        return StringUtils.hasText(search) || category != null || shop != null || StringUtils.hasText(brand)
                || minPrice != null || maxPrice != null || rating != null || inStock || onSale;
    }

    /** URL /products kem cac tieu chi hien tai (khong gom page) - dung cho phan trang. */
    public String toUrl(String path) {
        UriComponentsBuilder b = UriComponentsBuilder.fromPath(path);
        if (StringUtils.hasText(search)) b.queryParam("search", search.trim());
        if (category != null) b.queryParam("category", category);
        if (shop != null) b.queryParam("shop", shop);
        if (StringUtils.hasText(brand)) b.queryParam("brand", brand);
        if (minPrice != null) b.queryParam("minPrice", minPrice.toPlainString());
        if (maxPrice != null) b.queryParam("maxPrice", maxPrice.toPlainString());
        if (rating != null) b.queryParam("rating", rating);
        if (inStock) b.queryParam("inStock", true);
        if (onSale) b.queryParam("onSale", true);
        if (sort != null && sort != ProductSort.NEWEST) b.queryParam("sort", sort.name());
        return b.encode().build().toUriString();
    }
}
