package com.neopay.repository;

import com.neopay.entity.UserVip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserVipRepository extends JpaRepository<UserVip, Integer> {
    Optional<UserVip> findByAppIdAndUserId(String appId, String userId);
    boolean existsByAppIdAndUserId(String appId, String userId);
}
