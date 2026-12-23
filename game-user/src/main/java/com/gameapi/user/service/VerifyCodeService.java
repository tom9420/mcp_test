package com.gameapi.user.service;

import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.VerifyCodeLimitSnapshotDTO;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;
import com.gameapi.user.model.dto.VerifyCodeSendCommandDTO;
import com.gameapi.user.model.dto.VerifyCodeSendResultDTO;
import com.gameapi.user.model.dto.VerifyCodeVerifyCommandDTO;
import com.gameapi.user.model.dto.VerifyCodeVerifyResultDTO;
import com.gameapi.user.model.dto.VerifyTokenRecordDTO;
import java.security.SecureRandom;

/** 验证码发送与校验。不查询账号是否存在。 */
public final class VerifyCodeService {

    private static final int TOKEN_BYTES = 24;

    private final VerifyCodeStore store;
    private final VerifyCodeLimitSource limitSource;
    private final VerifyCodeHasher hasher;
    private final VerifyCodeSendSupport sendSupport;
    private final SecureRandom random = new SecureRandom();

    /**
     * 构造验证码服务。
     *
     * @param store 存储
     * @param countStore 频控计数
     * @param sender 发送端口
     * @param limitSource 已发布配置
     * @param hasher 哈希器
     */
    public VerifyCodeService(
            VerifyCodeStore store,
            VerifyCodeCountStore countStore,
            VerifyCodeSender sender,
            VerifyCodeLimitSource limitSource,
            VerifyCodeHasher hasher) {
        this.store = store;
        this.limitSource = limitSource;
        this.hasher = hasher;
        this.sendSupport = new VerifyCodeSendSupport(store, countStore, sender, hasher);
    }

    /**
     * 发送验证码。成功才计频控。
     *
     * @param command 发码命令
     * @return 请求号与冷却秒
     */
    public VerifyCodeSendResultDTO send(VerifyCodeSendCommandDTO command) {
        VerifyCodeScene scene = VerifyCodeNormalizer.requireScene(command.getScene());
        requireLogin(scene, command.getUserId());
        String targetKey = VerifyCodeNormalizer.requireTarget(scene, command.getTarget(), command.getCountryCode());
        VerifyCodeLimitSnapshotDTO snapshot = limitSource.current(command.getPlatform());
        VerifyCodeSwitchPolicy.requireMethodEnabled(scene, snapshot);
        pingStore();
        return sendSupport.sendLocked(command, scene, targetKey, snapshot);
    }

    /**
     * 校验验证码并签发 verifyToken。
     *
     * @param command 校验命令
     * @return 校验令牌
     */
    public VerifyCodeVerifyResultDTO verify(VerifyCodeVerifyCommandDTO command) {
        VerifyCodeScene scene = VerifyCodeNormalizer.requireScene(command.getScene());
        String targetKey = VerifyCodeNormalizer.requireTarget(scene, command.getTarget(), command.getCountryCode());
        pingStore();
        VerifyCodeRecordDTO record = requireRecord(command.getCodeRequestId(), scene, targetKey);
        VerifyCodeLimitSnapshotDTO snapshot = limitSource.current(command.getPlatform());
        String actual = hasher.hashCode(record.getCodeRequestId(), nullToEmpty(command.getCode()));
        if (!hasher.matches(record.getCodeHash(), actual)) {
            store.incrementFail(record, scene.channel(), snapshot.getCodeFailInvalidateCount());
            throw VerifyCodeFaults.invalid();
        }
        if (!store.consumeCode(record, scene.channel())) {
            throw VerifyCodeFaults.invalid();
        }
        return issueToken(scene, targetKey, snapshot);
    }

    private VerifyCodeRecordDTO requireRecord(String codeRequestId, VerifyCodeScene scene, String targetKey) {
        if (codeRequestId == null || codeRequestId.isBlank()) {
            throw VerifyCodeFaults.invalid();
        }
        VerifyCodeRecordDTO record = store.findByRequestId(codeRequestId.trim());
        if (record == null || !scene.name().equals(record.getScene()) || !targetKey.equals(record.getTargetKey())) {
            throw VerifyCodeFaults.invalid();
        }
        return record;
    }

    private VerifyCodeVerifyResultDTO issueToken(
            VerifyCodeScene scene, String targetKey, VerifyCodeLimitSnapshotDTO snapshot) {
        String token = nextToken();
        store.saveVerifyToken(
                hasher.hashToken(token),
                VerifyTokenRecordDTO.builder()
                        .scene(scene.name())
                        .targetKey(targetKey)
                        .used(false)
                        .build(),
                VerifyCodePolicy.ttlSeconds(scene.channel(), snapshot));
        return VerifyCodeVerifyResultDTO.builder().verifyToken(token).build();
    }

    private void pingStore() {
        try {
            store.ping();
        } catch (IllegalStateException ex) {
            throw VerifyCodeFaults.storeUnavailable(ex);
        }
    }

    private String nextToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return java.util.HexFormat.of().formatHex(bytes);
    }

    private static void requireLogin(VerifyCodeScene scene, long userId) {
        if (scene.loginRequired() && userId <= 0L) {
            throw VerifyCodeFaults.unauthorized();
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
