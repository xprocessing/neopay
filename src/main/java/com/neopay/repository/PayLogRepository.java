package com.neopay.repository;

import com.neopay.entity.PayLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;

@Repository
public interface PayLogRepository extends JpaRepository<PayLog, Integer> {
    @Query("DELETE FROM PayLog p WHERE p.createdAt < :before")
    void deleteByCreatedAtBefore(LocalDateTime before);
    long countByCreatedAtBefore(LocalDateTime before);
}
