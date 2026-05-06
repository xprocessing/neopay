package com.neopay.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "neopay_pay_config")
public class PayConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "pay_code", nullable = false, length = 30, unique = true)
    private String payCode;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String config;

    @Column(nullable = false)
    private Integer status = 1;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
