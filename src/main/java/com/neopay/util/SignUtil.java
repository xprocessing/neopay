package com.neopay.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * API签名工具 - 防重放、防篡改
 * 签名算法：MD5(key1=value1&key2=value2&app_key=xxx)
 */
public class SignUtil {

    /**
     * 生成MD5签名
     */
    public static String generateSign(Map<String, String> params, String appKey) {
        Map<String, String> filtered = new TreeMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (value != null && !value.isEmpty() && !"sign".equals(key)) {
                filtered.put(key, value);
            }
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : filtered.entrySet()) {
            sb.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
        }
        sb.append("app_key=").append(appKey);

        return md5Upper(sb.toString());
    }

    /**
     * 校验签名
     */
    public static boolean verifySign(Map<String, String> params, String appKey) {
        String sign = params.get("sign");
        if (sign == null || sign.isEmpty()) {
            return false;
        }
        String expectedSign = generateSign(params, appKey);
        return expectedSign.equals(sign);
    }

    /**
     * 校验时间戳（允许±30秒误差）
     */
    public static boolean verifyTimestamp(String timestampStr) {
        try {
            long timestamp = Long.parseLong(timestampStr);
            long now = System.currentTimeMillis() / 1000;
            return Math.abs(now - timestamp) <= 30;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * 防重放校验（基于Redis）
     */
    public static boolean checkNonce(StringRedisTemplate redisTemplate, String nonce, String timestamp) {
        String key = "neopay:nonce:" + nonce + ":" + timestamp;
        Boolean result = redisTemplate.opsForValue().setIfAbsent(key, "1", 30, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(result);
    }

    /**
     * 生成32位随机nonce
     */
    public static String generateNonce() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        Random random = new Random();
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < 32; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    /**
     * MD5加密并转为大写
     */
    public static String md5Upper(String str) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(str.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02X", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 algorithm not available", e);
        }
    }
}
