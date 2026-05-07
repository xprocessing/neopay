package com.neopay.repository;

import com.neopay.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Integer>, JpaSpecificationExecutor<Order> {
    Optional<Order> findByOrderNo(String orderNo);
    boolean existsByOrderNo(String orderNo);

    /** 查询指定时间范围内已支付订单的总金额 */
    @Query("SELECT COALESCE(SUM(o.amount), 0) FROM Order o WHERE o.payStatus = 1 AND o.createdAt >= :start AND o.createdAt <= :end")
    BigDecimal sumPaidAmountBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /** 查询指定时间范围内的订单数量 */
    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    /** 查询指定时间范围内已支付订单数量 */
    long countByPayStatusAndCreatedAtBetween(Integer payStatus, LocalDateTime start, LocalDateTime end);
}
