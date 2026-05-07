package com.neopay.util;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM 加解密工具（用于微信支付V3回调解密）
 *
 * 微信支付V3通知的ciphertext使用AES-256-GCM加密：
 * - key: 32字节的APIv3密钥
 * - iv: 回调中的nonce（12字节）
 * - aad: 回调中的associated_data（通常为"pay"或"transaction"）
 * - tag: ciphertext末尾的16字节认证标签（微信V3将其Base64编码后附加在密文后）
 */
public class AesGcmUtil {

    private static final int GCM_TAG_LENGTH = 128; // bits
    private static final int GCM_IV_LENGTH = 12;   // bytes

    /**
     * 解密微信支付V3回调的ciphertext
     *
     * @param ciphertext      Base64编码的密文（包含tag）
     * @param apiV3Key       32位APIv3密钥
     * @param nonce          12字节随机数（Base64编码）
     * @param associatedData 附加数据（通常为"pay"或"transaction"）
     * @return 解密后的明文，失败返回null
     */
    public static String decrypt(String ciphertext, String apiV3Key, String nonce, String associatedData) {
        try {
            byte[] keyBytes = apiV3Key.getBytes(StandardCharsets.UTF_8);
            byte[] nonceBytes = Base64.getDecoder().decode(nonce);
            byte[] ciphertextBytes = Base64.getDecoder().decode(ciphertext);
            byte[] aad = associatedData != null ? associatedData.getBytes(StandardCharsets.UTF_8) : new byte[0];

            // GCM解密时，密文最后16字节为auth tag
            byte[] decrypted = gcmDecrypt(keyBytes, nonceBytes, ciphertextBytes, aad);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * AES-256-GCM 解密
     */
    private static byte[] gcmDecrypt(byte[] key, byte[] iv, byte[] ciphertextWithTag, byte[] aad) throws Exception {
        // 微信V3的auth tag长度为16字节
        int tagLen = GCM_TAG_LENGTH / 8; // 16

        // 分离密文和tag
        byte[] ciphertext = new byte[ciphertextWithTag.length - tagLen];
        byte[] tag = new byte[tagLen];
        System.arraycopy(ciphertextWithTag, 0, ciphertext, 0, ciphertext.length);
        System.arraycopy(ciphertextWithTag, ciphertext.length, tag, 0, tagLen);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKeySpec keySpec = new SecretKeySpec(key, "AES");
        // GCM参数：IV + auth tag长度
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);

        cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);
        cipher.updateAAD(aad);
        return cipher.doFinal(ciphertext);
    }

    /**
     * AES-256-GCM 加密（工具方法，用于测试）
     */
    public static String encrypt(String plaintext, String apiV3Key, String nonce, String associatedData) {
        try {
            byte[] keyBytes = apiV3Key.getBytes(StandardCharsets.UTF_8);
            byte[] nonceBytes = Base64.getDecoder().decode(nonce);
            byte[] aad = associatedData != null ? associatedData.getBytes(StandardCharsets.UTF_8) : new byte[0];

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, "AES");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, nonceBytes);

            cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec);
            cipher.updateAAD(aad);
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // 返回密文+tag
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            return null;
        }
    }
}
