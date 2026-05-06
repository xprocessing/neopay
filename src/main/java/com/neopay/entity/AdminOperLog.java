package com.neopay.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "neopay_admin_oper_log")
public class AdminOperLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "admin_username", nullable = false, length = 32)
    private String adminUsername;

    @Column(name = "oper_ip", nullable = false, length = 50)
    private String operIp;

    @Column(name = "oper_type", nullable = false, length = 20)
    private String operType;

    @Column(name = "oper_content", nullable = false, length = 255)
    private String operContent;

    @Column(name = "before_value", columnDefinition = "LONGTEXT")
    private String beforeValue;

    @Column(name = "after_value", columnDefinition = "LONGTEXT")
    private String afterValue;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
