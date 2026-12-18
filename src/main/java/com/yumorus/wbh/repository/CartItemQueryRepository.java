package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Truy van gio hang cho phan he User (bo sung, KHONG sua CartItemRepository co san).
 * Fetch san phẩm + shop 1 lan de tranh N+1 khi hien gio hang nhom theo shop.
 */
public interface CartItemQueryRepository extends JpaRepository<CartItem, Long> {

    @Query("select ci from CartItem ci join fetch ci.product p join fetch p.shop s "
            + "where ci.user.id = :userId order by s.id, ci.createdAt desc, ci.id desc")
    List<CartItem> findCartWithProducts(@Param("userId") Long userId);

    @Query("select ci from CartItem ci join fetch ci.product p join fetch p.shop "
            + "where ci.id = :id and ci.user.id = :userId")
    Optional<CartItem> findOwned(@Param("id") Long id, @Param("userId") Long userId);

    @Query("select count(ci) from CartItem ci where ci.user.id = :userId")
    long countLines(@Param("userId") Long userId);

    @Query("select coalesce(sum(ci.quantity), 0) from CartItem ci where ci.user.id = :userId")
    long sumQuantity(@Param("userId") Long userId);
}
