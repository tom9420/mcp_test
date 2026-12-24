package com.gameapi.user.redis;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;
import com.gameapi.user.service.PasswordProofStore;
import org.springframework.data.redis.core.StringRedisTemplate;

/** 基于 Redis 的设密证明材料存储。复用已有验证码读写。 */
public final class RedisPasswordProofAccess implements PasswordProofStore {

    private final RedisVerifyCodeAccess verifyCodeAccess;
    private final RedisVerifyCodeCurrentAccess currentAccess;

    /**
     * 构造设密证明材料存储。
     *
     * @param redis Redis 模板
     */
    public RedisPasswordProofAccess(StringRedisTemplate redis) {
        this.verifyCodeAccess = new RedisVerifyCodeAccess(redis);
        this.currentAccess = new RedisVerifyCodeCurrentAccess(redis);
    }

    @Override
    public VerifyCodeRecordDTO findCurrent(VerifyCodeChannel channel, String targetKey) {
        return currentAccess.findCurrent(channel, targetKey);
    }

    @Override
    public int incrementFail(VerifyCodeRecordDTO record, VerifyCodeChannel channel, int maxFail) {
        return verifyCodeAccess.incrementFail(record, channel, maxFail);
    }

    @Override
    public boolean consumeCode(VerifyCodeRecordDTO record, VerifyCodeChannel channel) {
        return verifyCodeAccess.consumeCode(record, channel);
    }

    @Override
    public boolean consumeVerifyToken(String tokenHash, String scene, String targetKey) {
        return verifyCodeAccess.consumeVerifyToken(tokenHash, scene, targetKey);
    }

    @Override
    public void ping() {
        verifyCodeAccess.ping();
    }
}
