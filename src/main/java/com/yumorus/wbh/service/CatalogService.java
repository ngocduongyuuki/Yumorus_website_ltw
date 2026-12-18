package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.catalog.CategoryTileDto;
import com.yumorus.wbh.dto.catalog.ProductCardDto;
import com.yumorus.wbh.dto.catalog.ProductFilter;
import com.yumorus.wbh.dto.catalog.ProductSort;
import com.yumorus.wbh.entity.Category;
import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.repository.CatalogQueryRepository;
import com.yumorus.wbh.repository.CatalogQueryRepository.ProductStats;
import com.yumorus.wbh.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Nghiep vu xem/tim kiem san pham cho Guest va User. */
@Service
@RequiredArgsConstructor
public class CatalogService {

    /** Trang chu Guest: chi hien san pham da ban TREN 10 (sold > 10). */
    public static final long HOME_MIN_SOLD = 11;
    public static final int PAGE_SIZE = 12;
    public static final int MAX_PAGE_SIZE = 48;
    public static final String DEFAULT_IMAGE = "/images/yumorus-logo-transparent.png";

    /** Thuong hieu (loc theo tien to ten san pham). */
    public static final List<String> BRANDS = List.of(
            "Dior", "Chanel", "Yves Saint Laurent", "Tom Ford", "Creed", "Maison Francis Kurkdjian", "Kilian",
            "Le Labo", "Roja", "Gucci", "Versace", "Lancôme", "Narciso Rodriguez", "Giorgio Armani", "Hermès",
            "Guerlain", "Dolce & Gabbana", "Bvlgari", "Maison Margiela", "Calvin Klein");

    private final CatalogQueryRepository catalogQueryRepository;
    private final CategoryRepository categoryRepository;

    /** Tim kiem + loc + sap xep + phan trang. */
    @Transactional(readOnly = true)
    public Page<ProductCardDto> search(ProductFilter filter, int size) {
        normalize(filter);
        int pageSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        int page = Math.max(0, filter.getPage());
        CatalogQueryRepository.StatsPage result = catalogQueryRepository.search(filter, page * pageSize, pageSize);
        List<ProductCardDto> cards = toCards(result.rows());
        return new PageImpl<>(cards, PageRequest.of(page, pageSize), result.total());
    }

    /** Trang chu Guest: san pham da ban > 10, sap xep so luong ban giam dan. */
    @Transactional(readOnly = true)
    public Page<ProductCardDto> bestSellersOverTen(int page, int size) {
        ProductFilter f = new ProductFilter();
        f.setMinSold(HOME_MIN_SOLD);
        f.setSort(ProductSort.BEST_SELLING);
        f.setPage(page);
        return search(f, size);
    }

    /** Top 20 moi loai tren trang danh muc. */
    public static final int TOP_LIMIT = 20;
    public static final int TOP_PAGE_SIZE = 10;
    public static final List<ProductSort> TOP_TABS = List.of(
            ProductSort.NEWEST, ProductSort.BEST_SELLING, ProductSort.TOP_RATED, ProductSort.MOST_LIKED);

    /**
     * 20 san pham moi nhat / ban chay / danh gia cao / yeu thich nhat (theo danh muc, null = tat ca),
     * phan trang 10 san pham/trang (2 trang).
     */
    @Transactional(readOnly = true)
    public Page<ProductCardDto> top20(Long categoryId, ProductSort tab, int page) {
        ProductSort sort = TOP_TABS.contains(tab) ? tab : ProductSort.NEWEST;
        int lastPage = (TOP_LIMIT - 1) / TOP_PAGE_SIZE;
        int p = Math.max(0, Math.min(page, lastPage));
        ProductFilter f = new ProductFilter();
        f.setCategory(categoryId);
        f.setSort(sort);
        int offset = p * TOP_PAGE_SIZE;
        int limit = Math.min(TOP_PAGE_SIZE, TOP_LIMIT - offset);
        CatalogQueryRepository.StatsPage result = catalogQueryRepository.search(f, offset, limit);
        long total = Math.min(result.total(), TOP_LIMIT);
        return new PageImpl<>(toCards(result.rows()), PageRequest.of(p, TOP_PAGE_SIZE), total);
    }

    /** San pham cung danh muc (ban chay), bo san pham dang xem. */
    @Transactional(readOnly = true)
    public List<ProductCardDto> related(Long categoryId, Long excludeId, int limit) {
        ProductFilter f = new ProductFilter();
        f.setCategory(categoryId);
        f.setSort(ProductSort.BEST_SELLING);
        CatalogQueryRepository.StatsPage result = catalogQueryRepository.search(f, 0, limit + 1);
        return toCards(result.rows()).stream().filter(c -> !c.getId().equals(excludeId)).limit(limit).toList();
    }

    /** The san pham cho danh sach id bat ky, giu nguyen thu tu id truyen vao. */
    @Transactional(readOnly = true)
    public List<ProductCardDto> cardsFor(Collection<Long> productIds) {
        Map<Long, ProductStats> stats = catalogQueryRepository.statsFor(productIds);
        List<ProductStats> ordered = new ArrayList<>();
        for (Long id : productIds) {
            ordered.add(stats.getOrDefault(id, ProductStats.empty(id)));
        }
        return toCards(ordered);
    }

    @Transactional(readOnly = true)
    public List<Category> categories() {
        return categoryRepository.findAll(Sort.by("name"));
    }

    /** Danh muc kem so san pham va anh dai dien (chi danh muc co san pham). */
    @Transactional(readOnly = true)
    public List<CategoryTileDto> categoryTiles() {
        Map<Long, Long> counts = catalogQueryRepository.countByCategory();
        List<CategoryTileDto> tiles = new ArrayList<>();
        for (Category c : categories()) {
            long count = counts.getOrDefault(c.getId(), 0L);
            if (count == 0) continue;
            String img = catalogQueryRepository.topImageOfCategory(c.getId());
            tiles.add(new CategoryTileDto(c.getId(), c.getName(), count, img != null ? img : DEFAULT_IMAGE));
        }
        return tiles;
    }

    // ------------------------------------------------------------------

    /** Chuan hoa bo loc: cat khoang trang, doi cho gia neu nhap nguoc, gioi han do dai. */
    private void normalize(ProductFilter f) {
        if (f.getSearch() != null) {
            String s = f.getSearch().trim().replaceAll("\\s+", " ");
            f.setSearch(s.isEmpty() ? null : (s.length() > 100 ? s.substring(0, 100) : s));
        }
        if (f.getBrand() != null && f.getBrand().isBlank()) {
            f.setBrand(null);
        }
        BigDecimal min = f.getMinPrice();
        BigDecimal max = f.getMaxPrice();
        if (min != null && min.signum() < 0) f.setMinPrice(null);
        if (max != null && max.signum() < 0) f.setMaxPrice(null);
        if (f.getMinPrice() != null && f.getMaxPrice() != null && f.getMinPrice().compareTo(f.getMaxPrice()) > 0) {
            f.setMinPrice(max);
            f.setMaxPrice(min);
        }
        if (f.getRating() != null && (f.getRating() < 1 || f.getRating() > 5)) {
            f.setRating(null);
        }
        if (f.getSort() == null) {
            f.setSort(ProductSort.NEWEST);
        }
        if (f.getPage() < 0) {
            f.setPage(0);
        }
    }

    private List<ProductCardDto> toCards(List<ProductStats> rows) {
        List<Long> ids = rows.stream().map(ProductStats::productId).toList();
        Map<Long, Product> products = catalogQueryRepository.loadProducts(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        List<ProductCardDto> cards = new ArrayList<>();
        for (ProductStats st : rows) {
            Product p = products.get(st.productId());
            if (p == null) continue;
            cards.add(toCard(p, st));
        }
        return cards;
    }

    public static ProductCardDto toCard(Product p, ProductStats st) {
        return ProductCardDto.builder()
                .id(p.getId())
                .name(p.getName())
                .imageUrl(p.getImageLocation() != null && !p.getImageLocation().isBlank() ? p.getImageLocation() : DEFAULT_IMAGE)
                .price(p.getPrice())
                .finalPrice(p.getPriceAfterDiscount())
                .discount(p.getDiscount() == null ? 0 : p.getDiscount())
                .stock(p.getQuantity() == null ? 0 : p.getQuantity())
                .shopId(p.getShop() != null ? p.getShop().getId() : null)
                .shopName(p.getShop() != null ? p.getShop().getName() : "YUMORUS")
                .categoryId(p.getCategory() != null ? p.getCategory().getId() : null)
                .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
                .sold(st.sold())
                .rating(st.rating())
                .reviewCount(st.reviewCount())
                .likeCount(st.likeCount())
                .build();
    }
}
