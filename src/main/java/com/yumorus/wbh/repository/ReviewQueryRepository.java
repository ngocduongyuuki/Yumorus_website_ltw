package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.ProductReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Truy van danh gia cho phan he User (phan trang, thong ke so sao).
 * Tach rieng, khong sua ProductReviewRepository goc.
 */
public interface ReviewQueryRepository extends JpaRepository<ProductReview, Long> {

    Page<ProductReview> findByProductIdOrderByCreatedAtDescIdDesc(Long productId, Pageable pageable);

    @Query("select r.rating, count(r) from ProductReview r where r.product.id = :productId group by r.rating")
    List<Object[]> countByRating(@Param("productId") Long productId);

    boolean existsByUserIdAndProductId(Long userId, Long productId);

    @Query("select r.product.id from ProductReview r where r.user.id = :userId and r.product.id in :productIds")
    List<Long> findReviewedProductIds(@Param("userId") Long userId, @Param("productIds") java.util.Collection<Long> productIds);
}
