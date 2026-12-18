package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * Khoa ban ghi san pham khi dat hang (PESSIMISTIC_WRITE) de 2 nguoi mua cung luc khong ban vuot ton kho.
 * Bo sung rieng cho phan he User, KHONG sua ProductRepository co san.
 */
public interface CheckoutProductRepository extends JpaRepository<Product, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p join fetch p.shop where p.id in :ids order by p.id")
    List<Product> lockForCheckout(@Param("ids") Collection<Long> ids);
}
