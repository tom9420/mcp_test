package com.gameapi.user.redis;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;
import com.gameapi.user.service.VerifyCodeCurrentStore;
import com.gameapi.user.service.VerifyCodeKeys;
import org.springframework.data.redis.core.StringRedisTemplate;

/** 基于 Redis 读取当前验证码。键带前缀，记录本身带 TTL。 */
public final class RedisVerifyCodeCurrentAccess implements VerifyCodeCurrentStore {

    private static final String FIELD_REQUEST = "requestId";

    private static final String FIELD_HASH = "codeHash";

    private static final String FIELD_FAIL = "failCount";

    private static final String FIELD_SCENE = "scene";

    private static final String FIELD_TARGET = "targetKey";

    private final StringRedisTemplate redis;

    /**
     * 构造当前验证码读取。
     *
     * @param redis Redis 模板
     */
    public RedisVerifyCodeCurrentAccess(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public VerifyCodeRecordDTO findCurrent(VerifyCodeChannel channel, String targetKey) {
        String currentKey = VerifyCodeKeys.current(channel, targetKey);
        String requestId = (String) redis.opsForHash().get(currentKey, FIELD_REQUEST);
        if (requestId == null) {
            return null;
        }
        String failRaw = (String) redis.opsForHash().get(currentKey, FIELD_FAIL);
        return VerifyCodeRecordDTO.builder()
                .codeRequestId(requestId)
                .codeHash((String) redis.opsForHash().get(currentKey, FIELD_HASH))
                .failCount(failRaw == null ? 0 : Integer.parseInt(failRaw))
                .scene((String) redis.opsForHash().get(currentKey, FIELD_SCENE))
                .targetKey((String) redis.opsForHash().get(currentKey, FIELD_TARGET))
                .build();
    }
}
