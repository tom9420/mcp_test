package com.gameapi.user.service;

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
            rejectIfBlocked(command, channel, targetKey, snapshot);
            return issueAndSend(command, scene, targetKey, snapshot);
        } finally {
            store.unlock(channel, targetKey, lockToken);
        }
    }

    private void rejectIfBlocked(
            VerifyCodeSendCommandDTO command,
            VerifyCodeChannel channel,
            String targetKey,
            VerifyCodeLimitSnapshotDTO snapshot) {
        if (store.coolingDown(channel, targetKey)) {
            throw VerifyCodeFaults.cooldown();
        }
        Instant now = UtcTimes.now();
        rejectIfReached(
                countStore.readCount(VerifyCodeKeys.accountHour(channel, targetKey, now)),
                VerifyCodePolicy.accountHourly(channel, snapshot));
        rejectIfReached(
                countStore.readCount(VerifyCodeKeys.accountDay(channel, targetKey, now)),
                VerifyCodePolicy.accountDaily(channel, snapshot));
        rejectIfReached(
                countStore.readCount(VerifyCodeKeys.ipHour(channel, command.getClientIp(), now)),
                VerifyCodePolicy.ipHourly(channel, snapshot));
        rejectIfReached(
                countStore.readCount(VerifyCodeKeys.deviceHour(channel, command.getDeviceId(), now)),
                VerifyCodePolicy.deviceHourly(channel, snapshot));
        VerifyCodePolicy.dailyFullNoAutoIncrease(channel, snapshot);
    }

    private VerifyCodeSendResultDTO issueAndSend(
            VerifyCodeSendCommandDTO command,
            VerifyCodeScene scene,
            String targetKey,
            VerifyCodeLimitSnapshotDTO snapshot) {
        VerifyCodeChannel channel = scene.channel();
        String code = nextCode();
        String requestId = UUID.randomUUID().toString();
        dispatch(channel, targetKey, code);
        int ttl = VerifyCodePolicy.ttlSeconds(channel, snapshot);
        int cooldownSeconds = VerifyCodePolicy.cooldownSeconds(channel, snapshot);
        store.saveIssuedCode(newRecord(scene, targetKey, requestId, code), channel, ttl, cooldownSeconds);
        countSuccess(command, channel, targetKey);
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

    private void countSuccess(VerifyCodeSendCommandDTO command, VerifyCodeChannel channel, String targetKey) {
        Instant now = UtcTimes.now();
        int hourTtl = VerifyCodeWindows.hourTtlSeconds(now);
        countStore.incrementCount(VerifyCodeKeys.accountHour(channel, targetKey, now), hourTtl);
        countStore.incrementCount(
                VerifyCodeKeys.accountDay(channel, targetKey, now), VerifyCodeWindows.dayTtlSeconds(now));
        countStore.incrementCount(VerifyCodeKeys.ipHour(channel, command.getClientIp(), now), hourTtl);
        countStore.incrementCount(VerifyCodeKeys.deviceHour(channel, command.getDeviceId(), now), hourTtl);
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

    private static void rejectIfReached(int current, int limit) {
        if (current >= limit) {
            throw VerifyCodeFaults.rateLimited();
        }
    }
}
