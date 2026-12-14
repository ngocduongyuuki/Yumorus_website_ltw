package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, Long> {

    boolean existsByJti(String jti);

    @Modifying
    @Query("delete from RevokedToken r where r.expiresAt < :time")
    int deleteExpiredBefore(@Param("time") LocalDateTime time);
}
