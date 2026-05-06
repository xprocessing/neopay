package com.neopay.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

public class CommonUtil {

    private static final Random RANDOM = new Random();

    /**
     * 生成订单号：时间戳(14位) + 随机6位数字
     */
    public static String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int randomNum = RANDOM.nextInt(900000) + 100000;
        return timestamp + randomNum;
    }

    /**
     * 生成32位随机app_id
     */
    public static String generateAppId() {
        return "prod_" + generateRandomString(28);
    }

    /**
     * 生成64位随机app_key
     */
    public static String generateAppKey() {
        return generateRandomString(64);
    }

    /**
     * 生成指定长度随机字符串
     */
    public static String generateRandomString(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
