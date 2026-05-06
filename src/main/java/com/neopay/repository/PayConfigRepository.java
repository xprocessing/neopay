package com.neopay.repository;

import com.neopay.entity.PayConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface PayConfigRepository extends JpaRepository<PayConfig, Integer> {
    Optional<PayConfig> findByPayCode(String payCode);
}
