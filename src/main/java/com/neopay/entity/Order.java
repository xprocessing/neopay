package com.neopay.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "neopay_order")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "order_no", nullable = false, length = 40, unique = true)
    private String orderNo;

    @Column(name = "app_id", nullable = false, length = 40)
    private String appId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "plan_id", nullable = false)
    private Integer planId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "pay_type", length = 20)
    private String payType;

    @Column(name = "pay_status", nullable = false)
    private Integer payStatus = 0;

    @Column(name = "pay_time")
    private LocalDateTime payTime;

    @Column(name = "trade_no", length = 100)
    private String tradeNo;

    @Column(name = "return_url", length = 255)
    private String returnUrl;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
