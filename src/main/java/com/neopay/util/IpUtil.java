package com.neopay.util;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;

public class IpUtil {

    /**
     * 获取客户端真实IP（支持多层代理）
     */
    public static String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多个代理取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    /**
     * 检查IP是否在白名单中（支持精确IP和CIDR范围）
     * 白名单格式示例：127.0.0.1, 101.226.0.0/16, 140.210.0.0/16
     */
    public static boolean isIpAllowed(String clientIp, String[] whitelist) {
        if (whitelist == null || whitelist.length == 0) {
            return false;
        }
        for (String entry : whitelist) {
            entry = entry.trim();
            if (entry.isEmpty()) {
                continue;
            }
            if (entry.contains("/")) {
                // CIDR 格式
                if (isIpInCidr(clientIp, entry)) {
                    return true;
                }
            } else {
                // 精确匹配
                if (clientIp.equals(entry)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 检查IP是否在CIDR范围内
     */
    public static boolean isIpInCidr(String ip, String cidr) {
        try {
            String[] parts = cidr.split("/");
            String networkAddress = parts[0];
            int prefixLength = Integer.parseInt(parts[1]);

            InetAddress addr = InetAddress.getByName(ip);
            InetAddress network = InetAddress.getByName(networkAddress);

            byte[] ipBytes = addr.getAddress();
            byte[] networkBytes = network.getAddress();

            // 处理 IPv4 和 IPv6 长度不一致问题
            int byteLength = Math.min(ipBytes.length, networkBytes.length);

            int fullBytes = prefixLength / 8;
            int remainingBits = prefixLength % 8;

            // 逐字节比较
            for (int i = 0; i < byteLength; i++) {
                if (i < fullBytes) {
                    if (ipBytes[i] != networkBytes[i]) {
                        return false;
                    }
                } else if (i == fullBytes && remainingBits > 0) {
                    int mask = 0xFF << (8 - remainingBits);
                    if ((ipBytes[i] & mask) != (networkBytes[i] & mask)) {
                        return false;
                    }
                } else if (i > fullBytes) {
                    break;
                }
            }
            return true;
        } catch (UnknownHostException | NumberFormatException e) {
            return false;
        }
    }

    /**
     * 将逗号分隔的IP/CIDR字符串解析为数组
     */
    public static String[] parseWhitelist(String whitelistStr) {
        if (whitelistStr == null || whitelistStr.isBlank()) {
            return new String[0];
        }
        return whitelistStr.split(",");
    }
}
