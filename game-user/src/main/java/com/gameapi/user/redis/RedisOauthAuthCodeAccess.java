package com.gameapi.user.redis;

import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.service.OauthAuthCodeStore;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/** 基于 Redis 的授权码与 state 一次性消费。键带前缀和 TTL。 */
public final class RedisOauthAuthCodeAccess implements OauthAuthCodeStore {

    private static final String CODE_KEY_PREFIX = OauthEnvKeys.AUTH_CODE_KEY_PREFIX + "code:";

    private static final String STATE_KEY_PREFIX = OauthEnvKeys.AUTH_CODE_KEY_PREFIX + "state:";

    private static final String PING_FAILED = "oauth redis ping failed";

    private static final DefaultRedisScript<Long> CONSUME_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('EXISTS', KEYS[1]) == 1 or redis.call('EXISTS', KEYS[2]) == 1 then return 0 end "
                    + "redis.call('SET', KEYS[1], '1', 'EX', ARGV[1]) "
                    + "redis.call('SET', KEYS[2], '1', 'EX', ARGV[1]) "
                    + "return 1",
            Long.class);

    private final StringRedisTemplate redis;

    /**
     * 构造 Redis 访问。
     *
     * @param redis Redis 模板
     */
    public RedisOauthAuthCodeAccess(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public boolean consumeOnce(String codeHash, String stateHash) {
        Long consumed = redis.execute(
                CONSUME_SCRIPT,
                List.of(CODE_KEY_PREFIX + codeHash, STATE_KEY_PREFIX + stateHash),
                String.valueOf(OauthEnvKeys.AUTH_CODE_TTL_SECONDS));
        return consumed != null && consumed == 1L;
    }

    @Override
    public void ping() {
        try {
            String pong = redis.execute(RedisConnection::ping);
            if (pong == null || pong.isBlank()) {
                throw new IllegalStateException(PING_FAILED);
            }
        } catch (DataAccessException ex) {
            throw new IllegalStateException(PING_FAILED, ex);
        }
    }
}
