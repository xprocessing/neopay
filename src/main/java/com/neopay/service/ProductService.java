package com.neopay.service;

import com.neopay.entity.Product;
import com.neopay.repository.ProductRepository;
import com.neopay.util.CommonUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    public Product createProduct(String name, String logo, Integer status) {
        Product product = new Product();
        product.setAppId(CommonUtil.generateAppId());
        product.setAppKey(CommonUtil.generateAppKey());
        product.setName(name);
        product.setLogo(logo != null ? logo : "");
        product.setStatus(status != null ? status : 1);
        return productRepository.save(product);
    }

    public Optional<Product> findById(Integer id) {
        return productRepository.findById(id);
    }

    public Optional<Product> findByAppId(String appId) {
        return productRepository.findByAppId(appId);
    }

    public java.util.List<Product> findAll() {
        return productRepository.findAll();
    }

    public Product updateProduct(Product product) {
        return productRepository.save(product);
    }
}
