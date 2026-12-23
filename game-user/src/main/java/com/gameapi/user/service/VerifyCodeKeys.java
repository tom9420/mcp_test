package com.gameapi.user.service;

import com.gameapi.user.constant.VerifyCodeLimits;
import com.gameapi.user.enums.VerifyCodeChannel;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

/** 验证码 Redis 键。目标与设备号只写入摘要。 */
public final class VerifyCodeKeys {

    private VerifyCodeKeys() {
        // 禁止实例化。
    }

    /**
     * 当前验证码键。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @return Redis 键
     */
    public static String current(VerifyCodeChannel channel, String targetKey) {
        return VerifyCodeLimits.prefixed("cur:" + channel.name() + ":" + digest(targetKey));
    }

    /**
     * 请求号索引键。
     *
     * @param codeRequestId 请求号
     * @return Redis 键
     */
    public static String request(String codeRequestId) {
        return VerifyCodeLimits.prefixed("req:" + codeRequestId);
    }

    /**
     * 冷却键。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @return Redis 键
     */
    public static String cooldown(VerifyCodeChannel channel, String targetKey) {
        return VerifyCodeLimits.prefixed("cd:" + channel.name() + ":" + digest(targetKey));
    }

    /**
     * 短锁键。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @return Redis 键
     */
    public static String lock(VerifyCodeChannel channel, String targetKey) {
        return VerifyCodeLimits.prefixed("lk:" + channel.name() + ":" + digest(targetKey));
    }

    /**
     * 账号小时计数键。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @param now 当前时刻
     * @return Redis 键
     */
    public static String accountHour(VerifyCodeChannel channel, String targetKey, Instant now) {
        return VerifyCodeLimits.prefixed(
                "h:" + channel.name() + ":acct:" + digest(targetKey) + ":" + VerifyCodeWindows.hourStamp(now));
    }

    /**
     * 账号日计数键。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @param now 当前时刻
     * @return Redis 键
     */
    public static String accountDay(VerifyCodeChannel channel, String targetKey, Instant now) {
        return VerifyCodeLimits.prefixed(
                "d:" + channel.name() + ":acct:" + digest(targetKey) + ":" + VerifyCodeWindows.dayStamp(now));
    }

    /**
     * IP 小时计数键。
     *
     * @param channel 通道
     * @param clientIp 客户端 IP
     * @param now 当前时刻
     * @return Redis 键
     */
    public static String ipHour(VerifyCodeChannel channel, String clientIp, Instant now) {
        return VerifyCodeLimits.prefixed(
                "h:" + channel.name() + ":ip:" + digest(clientIp) + ":" + VerifyCodeWindows.hourStamp(now));
    }

    /**
     * 设备小时计数键。
     *
     * @param channel 通道
     * @param deviceId 设备号
     * @param now 当前时刻
     * @return Redis 键
     */
    public static String deviceHour(VerifyCodeChannel channel, String deviceId, Instant now) {
        return VerifyCodeLimits.prefixed(
                "h:" + channel.name() + ":dev:" + digest(deviceId) + ":" + VerifyCodeWindows.hourStamp(now));
    }

    /**
     * 校验令牌键。
     *
     * @param tokenHash 令牌哈希
     * @return Redis 键
     */
    public static String verifyToken(String tokenHash) {
        return VerifyCodeLimits.prefixed("vt:" + tokenHash);
    }

    private static String digest(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("sha-256 unavailable", ex);
        }
    }
}
