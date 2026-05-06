package com.neopay.repository;

import com.neopay.entity.Plan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PlanRepository extends JpaRepository<Plan, Integer> {
    List<Plan> findByAppIdAndStatusOrderBySortDesc(String appId, Integer status);
    List<Plan> findByAppIdOrderBySortDesc(String appId);
}
