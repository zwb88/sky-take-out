package com.sky.utils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * 回调签名工具（HMAC-SHA256）
 *
 * 真实微信支付用的是「平台证书 + SHA256withRSA」，本项目的模拟回调没有证书体系，
 * 用 HMAC 做同构实现：签名串 = timestamp + "\n" + nonce + "\n" + body，
 * 验签不通过一律拒收，业务代码一行都不进。
 */
public class PaySignUtil {

    private static final String ALGORITHM = "HmacSHA256";

    private PaySignUtil() {
    }

    public static String sign(String secret, String timestamp, String nonce, String body) {
        try {
            String content = timestamp + "\n" + nonce + "\n" + body;
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            byte[] raw = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException("回调签名计算失败", e);
        }
    }

    /**
     * 验签：时间戳容差 + 常量时间比较
     *
     * @param toleranceSeconds 允许的时间偏差（秒），超过视为重放攻击
     */
    public static boolean verify(String secret, String timestamp, String nonce, String body,
                                 String signature, long toleranceSeconds) {
        if (timestamp == null || nonce == null || signature == null) {
            return false;
        }
        long ts;
        try {
            ts = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            return false;
        }
        // 防重放：超过容差窗口的请求直接拒绝
        long now = System.currentTimeMillis() / 1000;
        if (Math.abs(now - ts) > toleranceSeconds) {
            return false;
        }
        String expected = sign(secret, timestamp, nonce, body);
        // 常量时间比较，避免通过响应耗时逐字符猜测签名
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }
}
