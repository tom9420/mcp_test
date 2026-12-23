package com.gameapi.user.service;

import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.constant.VerifyCodeLimits;
import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.VerifyCodeLimitSnapshotDTO;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;
import com.gameapi.user.model.dto.VerifyCodeSendCommandDTO;
import com.gameapi.user.model.dto.VerifyCodeSendResultDTO;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/** 发码锁、冷却、频控与成功计数。 */
@Slf4j
public final class VerifyCodeSendSupport {

    private final VerifyCodeStore store;
    private final VerifyCodeCountStore countStore;
    private final VerifyCodeSender sender;
    private final VerifyCodeHasher hasher;
    private final SecureRandom random = new SecureRandom();

    /**
     * 构造发码辅助。
     *
     * @param store 验证码存储
     * @param countStore 频控计数
     * @param sender 发送端口
     * @param hasher 哈希器
     */
    public VerifyCodeSendSupport(
            VerifyCodeStore store, VerifyCodeCountStore countStore, VerifyCodeSender sender, VerifyCodeHasher hasher) {
        this.store = store;
        this.countStore = countStore;
        this.sender = sender;
        this.hasher = hasher;
    }

    /**
     * 在短锁内完成冷却、频控、发送与计数。
     *
     * @param command 发码命令
     * @param scene 场景
     * @param targetKey 规范化目标
     * @param snapshot 已发布快照
     * @return 请求号与冷却秒
     */
    public VerifyCodeSendResultDTO sendLocked(
            VerifyCodeSendCommandDTO command,
            VerifyCodeScene scene,
            String targetKey,
            VerifyCodeLimitSnapshotDTO snapshot) {
        String lockToken = UUID.randomUUID().toString();
        VerifyCodeChannel channel = scene.channel();
        if (!store.tryLock(channel, targetKey, lockToken, VerifyCodeLimits.LOCK_TTL_SECONDS)) {
            throw VerifyCodeFaults.cooldown();
        }
        try {
            rejectIfCooling(channel, targetKey);
            return issueAndSend(command, scene, targetKey, snapshot);
        } finally {
            store.unlock(channel, targetKey, lockToken);
        }
    }

    private void rejectIfCooling(VerifyCodeChannel channel, String targetKey) {
        if (store.coolingDown(channel, targetKey)) {
            throw VerifyCodeFaults.cooldown();
        }
    }

    private VerifyCodeSendResultDTO issueAndSend(
            VerifyCodeSendCommandDTO command,
            VerifyCodeScene scene,
            String targetKey,
            VerifyCodeLimitSnapshotDTO snapshot) {
        VerifyCodeChannel channel = scene.channel();
        String code = nextCode();
        String requestId = UUID.randomUUID().toString();
        ReservedCounts reserved = reserveCounts(command, channel, targetKey, snapshot);
        try {
            dispatch(channel, targetKey, code);
        } catch (ApiException ex) {
            reserved.rollback(countStore);
            throw ex;
        }
        int ttl = VerifyCodePolicy.ttlSeconds(channel, snapshot);
        int cooldownSeconds = VerifyCodePolicy.cooldownSeconds(channel, snapshot);
        store.saveIssuedCode(newRecord(scene, targetKey, requestId, code), channel, ttl, cooldownSeconds);
        if (log.isInfoEnabled()) {
            log.info("verification code issued scene={}", scene.name());
        }
        return VerifyCodeSendResultDTO.builder()
                .codeRequestId(requestId)
                .cooldownSeconds(cooldownSeconds)
                .build();
    }

    private VerifyCodeRecordDTO newRecord(VerifyCodeScene scene, String targetKey, String requestId, String code) {
        return VerifyCodeRecordDTO.builder()
                .codeRequestId(requestId)
                .codeHash(hasher.hashCode(requestId, code))
                .failCount(0)
                .scene(scene.name())
                .targetKey(targetKey)
                .build();
    }

    private ReservedCounts reserveCounts(
            VerifyCodeSendCommandDTO command,
            VerifyCodeChannel channel,
            String targetKey,
            VerifyCodeLimitSnapshotDTO snapshot) {
        Instant now = UtcTimes.now();
        int hourTtl = VerifyCodeWindows.hourTtlSeconds(now);
        ReservedCounts reserved = new ReservedCounts();
        reserved.hold(
                countStore,
                VerifyCodeKeys.accountHour(channel, targetKey, now),
                hourTtl,
                VerifyCodePolicy.accountHourly(channel, snapshot));
        reserved.hold(
                countStore,
                VerifyCodeKeys.accountDay(channel, targetKey, now),
                VerifyCodeWindows.dayTtlSeconds(now),
                VerifyCodePolicy.accountDaily(channel, snapshot));
        reserved.hold(
                countStore,
                VerifyCodeKeys.ipHour(channel, command.getClientIp(), now),
                hourTtl,
                VerifyCodePolicy.ipHourly(channel, snapshot));
        reserved.hold(
                countStore,
                VerifyCodeKeys.deviceHour(channel, command.getDeviceId(), now),
                hourTtl,
                VerifyCodePolicy.deviceHourly(channel, snapshot));
        return reserved;
    }

    private void dispatch(VerifyCodeChannel channel, String targetKey, String code) {
        try {
            sender.send(channel, targetKey, code);
        } catch (IllegalStateException ex) {
            throw VerifyCodeFaults.sendFailed(ex);
        }
    }

    private String nextCode() {
        int value = random.nextInt(VerifyCodeLimits.CODE_BOUND);
        return String.format("%0" + VerifyCodeLimits.CODE_DIGITS + "d", value);
    }

    private static final class ReservedCounts {

        private final List<String> keys = new ArrayList<>();

        private void hold(VerifyCodeCountStore countStore, String key, int ttlSeconds, int limit) {
            if (!countStore.tryIncrement(key, ttlSeconds, limit)) {
                rollback(countStore);
                throw VerifyCodeFaults.rateLimited();
            }
            keys.add(key);
        }

        private void rollback(VerifyCodeCountStore countStore) {
            for (int i = keys.size() - 1; i >= 0; i--) {
                countStore.decrement(keys.get(i));
            }
            keys.clear();
        }
    }
}
