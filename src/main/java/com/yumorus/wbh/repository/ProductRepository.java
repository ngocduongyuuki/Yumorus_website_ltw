package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByCategoryId(Long categoryId);
    List<Product> findByNameContainingIgnoreCase(String keyword);
    List<Product> findByDiscountGreaterThan(Integer minDiscount);

    // ----- Vendor (Shop) -----
    List<Product> findByShopIdOrderByDateCreatedDesc(Long shopId);

    List<Product> findByShopIdAndNameContainingIgnoreCaseOrderByDateCreatedDesc(Long shopId, String keyword);

    Optional<Product> findByIdAndShopId(Long id, Long shopId);

    long countByShopId(Long shopId);
}
