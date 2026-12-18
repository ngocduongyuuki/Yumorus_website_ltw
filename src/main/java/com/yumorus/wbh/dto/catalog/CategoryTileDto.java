package com.yumorus.wbh.dto.catalog;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** O danh muc tren trang chu (ten, so san pham, anh dai dien). */
@Getter
@AllArgsConstructor
public class CategoryTileDto {
    private final Long id;
    private final String name;
    private final long productCount;
    private final String imageUrl;
}
