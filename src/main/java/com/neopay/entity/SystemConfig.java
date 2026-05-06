package com.neopay.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "neopay_system")
public class SystemConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "config_key", nullable = false, length = 50, unique = true)
    private String configKey;

    @Column(name = "config_value", nullable = false, columnDefinition = "LONGTEXT")
    private String configValue;
}
