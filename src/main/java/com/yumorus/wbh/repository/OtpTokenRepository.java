package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.OtpToken;
import com.yumorus.wbh.entity.OtpType;
import com.yumorus.wbh.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {

    Optional<OtpToken> findTopByUserAndTypeOrderByCreatedAtDesc(User user, OtpType type);

    Optional<OtpToken> findTopByUserAndTypeAndUsedFalseOrderByCreatedAtDesc(User user, OtpType type);

    @Modifying
    @Query("update OtpToken o set o.used = true where o.user = :user and o.type = :type and o.used = false")
    int invalidateActive(@Param("user") User user, @Param("type") OtpType type);

    @Modifying
    @Query("delete from OtpToken o where o.expiresAt < :time")
    int deleteExpiredBefore(@Param("time") LocalDateTime time);
}
