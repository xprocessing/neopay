package com.neopay.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // 禁用默认登录页，使用自定义后台登录
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            // 禁用CSRF（我们自己实现）
            .csrf(csrf -> csrf.disable())
            // 允许所有请求（我们自己用拦截器控制权限）
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/**").permitAll()
            )
            // 禁用session管理（我们自己管理 session）
            .sessionManagement(session -> session.disable())
            // 禁用headers（我们自己添加安全头）
            .headers(headers -> headers.disable());

        return http.build();
    }
}
