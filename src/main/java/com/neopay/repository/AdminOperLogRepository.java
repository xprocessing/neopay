package com.neopay.repository;

import com.neopay.entity.AdminOperLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminOperLogRepository extends JpaRepository<AdminOperLog, Integer>,
        JpaSpecificationExecutor<AdminOperLog> {
}
