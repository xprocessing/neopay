package com.neopay.repository;

import com.neopay.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Integer> {
    Optional<Product> findByAppId(String appId);
    boolean existsByAppId(String appId);
}
