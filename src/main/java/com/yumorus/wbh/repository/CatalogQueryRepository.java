package com.yumorus.wbh.repository;

import com.yumorus.wbh.dto.catalog.ProductFilter;
import com.yumorus.wbh.dto.catalog.ProductSort;
import com.yumorus.wbh.entity.OrderStatus;
import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.entity.ShopStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Truy van san pham cho trang Guest/User: tim kiem + loc da tieu chi + sap xep theo
 * so luong da ban (don DELIVERED), diem danh gia trung binh, luot yeu thich.
 * Chi lay san pham thuoc shop dang hoat dong (ShopStatus.ACTIVE).
 */
@Repository
public class CatalogQueryRepository {

    /** Thong ke 1 san pham. */
    public record ProductStats(Long productId, long sold, double rating, long reviewCount, long likeCount) {
        public static ProductStats empty(Long id) {
            return new ProductStats(id, 0, 0, 0, 0);
        }
    }

    /** 1 trang ket qua: danh sach thong ke (dung thu tu) + tong so ban ghi. */
    public record StatsPage(List<ProductStats> rows, long total) {
    }

    @PersistenceContext
    private EntityManager em;

    private static String sold(String a) {
        return "(select coalesce(sum(" + a + ".quantity), 0) from OrderDetail " + a
                + " where " + a + ".product = p and " + a + ".order.orderStatus = :delivered)";
    }

    private static String rating(String a) {
        return "(select coalesce(avg(" + a + ".rating), 0.0) from ProductReview " + a + " where " + a + ".product = p)";
    }

    private static String reviews(String a) {
        return "(select count(" + a + ") from ProductReview " + a + " where " + a + ".product = p)";
    }

    private static String likes(String a) {
        return "(select count(" + a + ") from Wishlist " + a + " where " + a + ".product = p)";
    }

    private static final String PRICE = "(p.price * (100 - p.discount) / 100)";

    private static final String FROM = " from Product p join p.shop s join p.category c";

    public StatsPage search(ProductFilter f, int offset, int limit) {
        Map<String, Object> params = new LinkedHashMap<>();
        String where = buildWhere(f, params);

        String select = "select p.id, " + sold("d1") + ", " + rating("r1") + ", " + reviews("r2") + ", " + likes("w1")
                + FROM + where + orderBy(f.getSort());
        TypedQuery<Object[]> q = em.createQuery(select, Object[].class);
        q.setParameter("delivered", OrderStatus.DELIVERED);
        params.forEach(q::setParameter);
        q.setFirstResult(offset);
        q.setMaxResults(limit);
        List<ProductStats> rows = q.getResultList().stream().map(CatalogQueryRepository::toStats).toList();

        TypedQuery<Long> cq = em.createQuery("select count(p)" + FROM + where, Long.class);
        if (where.contains(":delivered")) {
            cq.setParameter("delivered", OrderStatus.DELIVERED);
        }
        params.forEach(cq::setParameter);
        long total = cq.getSingleResult();
        return new StatsPage(rows, total);
    }

    /** Thong ke cho danh sach san pham bat ky (dung cho trang yeu thich, da xem, chi tiet). */
    public Map<Long, ProductStats> statsFor(Collection<Long> productIds) {
        Map<Long, ProductStats> result = new LinkedHashMap<>();
        if (productIds == null || productIds.isEmpty()) return result;
        String jpql = "select p.id, " + sold("d1") + ", " + rating("r1") + ", " + reviews("r2") + ", " + likes("w1")
                + " from Product p where p.id in :ids";
        em.createQuery(jpql, Object[].class)
                .setParameter("delivered", OrderStatus.DELIVERED)
                .setParameter("ids", productIds)
                .getResultList()
                .forEach(row -> {
                    ProductStats st = toStats(row);
                    result.put(st.productId(), st);
                });
        return result;
    }

    /** Nap san pham (kem shop, danh muc) theo id. */
    public List<Product> loadProducts(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return em.createQuery("select p from Product p join fetch p.shop join fetch p.category where p.id in :ids",
                        Product.class)
                .setParameter("ids", ids)
                .getResultList();
    }

    /** So san pham dang ban theo tung danh muc (shop ACTIVE). */
    public Map<Long, Long> countByCategory() {
        Map<Long, Long> map = new LinkedHashMap<>();
        em.createQuery("select c.id, count(p)" + FROM + " where s.status = :active group by c.id", Object[].class)
                .setParameter("active", ShopStatus.ACTIVE)
                .getResultList()
                .forEach(r -> map.put((Long) r[0], ((Number) r[1]).longValue()));
        return map;
    }

    /** Anh dai dien cho danh muc: anh san pham ban chay nhat trong danh muc. */
    public String topImageOfCategory(Long categoryId) {
        List<String> list = em.createQuery("select p.imageLocation" + FROM
                        + " where s.status = :active and c.id = :cat and p.imageLocation is not null"
                        + " order by " + sold("d1") + " desc, p.id desc", String.class)
                .setParameter("active", ShopStatus.ACTIVE)
                .setParameter("delivered", OrderStatus.DELIVERED)
                .setParameter("cat", categoryId)
                .setMaxResults(1)
                .getResultList();
        return list.isEmpty() ? null : list.get(0);
    }

    // ------------------------------------------------------------------

    private String buildWhere(ProductFilter f, Map<String, Object> params) {
        List<String> conds = new ArrayList<>();
        conds.add("s.status = :active");
        params.put("active", ShopStatus.ACTIVE);

        String kw = f.getSearchTrimmed();
        if (kw != null) {
            conds.add("(lower(p.name) like :kw escape '!' or lower(s.name) like :kw escape '!'"
                    + " or lower(c.name) like :kw escape '!')");
            params.put("kw", "%" + escapeLike(kw.toLowerCase()) + "%");
        }
        if (f.getCategory() != null) {
            conds.add("c.id = :cat");
            params.put("cat", f.getCategory());
        }
        if (f.getShop() != null) {
            conds.add("s.id = :shop");
            params.put("shop", f.getShop());
        }
        if (StringUtils.hasText(f.getBrand())) {
            conds.add("lower(p.name) like :brand escape '!'");
            params.put("brand", escapeLike(f.getBrand().trim().toLowerCase()) + "%");
        }
        if (f.getMinPrice() != null) {
            conds.add(PRICE + " >= :minPrice");
            params.put("minPrice", f.getMinPrice());
        }
        if (f.getMaxPrice() != null) {
            conds.add(PRICE + " <= :maxPrice");
            params.put("maxPrice", f.getMaxPrice());
        }
        if (f.getRating() != null) {
            conds.add(rating("r9") + " >= :minRating");
            params.put("minRating", f.getRating().doubleValue());
        }
        if (f.isInStock()) {
            conds.add("p.quantity > 0");
        }
        if (f.isOnSale()) {
            conds.add("p.discount > 0");
        }
        if (f.getMinSold() != null) {
            conds.add(sold("d9") + " >= :minSold");
            params.put("minSold", f.getMinSold());
        }
        return " where " + String.join(" and ", conds);
    }

    private static String orderBy(ProductSort sort) {
        ProductSort s = sort == null ? ProductSort.NEWEST : sort;
        return switch (s) {
            case BEST_SELLING -> " order by " + sold("d2") + " desc, p.id desc";
            case TOP_RATED -> " order by " + rating("r3") + " desc, " + reviews("r4") + " desc, p.id desc";
            case MOST_LIKED -> " order by " + likes("w2") + " desc, p.id desc";
            case PRICE_ASC -> " order by " + PRICE + " asc, p.id asc";
            case PRICE_DESC -> " order by " + PRICE + " desc, p.id desc";
            case NEWEST -> " order by p.dateCreated desc, p.id desc";
        };
    }

    private static String escapeLike(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_").replace("[", "![");
    }

    private static ProductStats toStats(Object[] r) {
        return new ProductStats((Long) r[0],
                r[1] == null ? 0 : ((Number) r[1]).longValue(),
                r[2] == null ? 0 : ((Number) r[2]).doubleValue(),
                r[3] == null ? 0 : ((Number) r[3]).longValue(),
                r[4] == null ? 0 : ((Number) r[4]).longValue());
    }
}
