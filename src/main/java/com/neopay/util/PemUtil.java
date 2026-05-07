package com.neopay.util;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * PEM格式证书/私钥解析工具
 */
public class PemUtil {

    /**
     * 从PEM字符串加载X509证书
     */
    public static X509Certificate loadCertificateFromString(String pem) {
        try {
            String normalized = pem
                    .replace("-----BEGIN CERTIFICATE-----", "")
                    .replace("-----END CERTIFICATE-----", "")
                    .replaceAll("\\s", "");

            byte[] der = Base64.getDecoder().decode(normalized);
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            return (X509Certificate) cf.generateCertificate(new ByteArrayInputStream(der));
        } catch (Exception e) {
            throw new RuntimeException("解析PEM证书失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从PEM字符串加载PKCS#8格式RSA私钥
     */
    public static PrivateKey loadPrivateKeyFromString(String privateKeyPem) {
        try {
            String normalized = privateKeyPem
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");

            byte[] keyBytes = Base64.getDecoder().decode(normalized);
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
            KeyFactory kf = KeyFactory.getInstance("RSA");
            return kf.generatePrivate(keySpec);
        } catch (Exception e) {
            throw new RuntimeException("解析PEM私钥失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从InputStream加载X509证书
     */
    public static X509Certificate loadCertificateFromStream(InputStream in) {
        try {
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            return (X509Certificate) cf.generateCertificate(in);
        } catch (Exception e) {
            throw new RuntimeException("加载证书流失败: " + e.getMessage(), e);
        }
    }
}
