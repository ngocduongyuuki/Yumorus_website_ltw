package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.ViewedProduct;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ViewedProductRepository extends JpaRepository<ViewedProduct, Long> {

    Optional<ViewedProduct> findByUserIdAndProductId(Long userId, Long productId);

    @Query("select v.product.id from ViewedProduct v where v.user.id = :userId order by v.viewedAt desc, v.id desc")
    List<Long> findRecentProductIds(@Param("userId") Long userId, Pageable pageable);

    @Query("select v.id from ViewedProduct v where v.user.id = :userId order by v.viewedAt desc, v.id desc")
    List<Long> findIdsNewestFirst(@Param("userId") Long userId);

    long countByUserId(Long userId);

    @Modifying
    @Query("delete from ViewedProduct v where v.user.id = :userId")
    int deleteAllByUser(@Param("userId") Long userId);

    @Modifying
    @Query("delete from ViewedProduct v where v.user.id = :userId and v.product.id = :productId")
    int deleteOne(@Param("userId") Long userId, @Param("productId") Long productId);
}
