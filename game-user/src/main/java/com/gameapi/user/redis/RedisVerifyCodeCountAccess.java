package com.gameapi.user.redis;

import com.gameapi.user.service.VerifyCodeCountStore;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/** 基于 Redis 的验证码频控计数。键带 TTL。 */
public final class RedisVerifyCodeCountAccess implements VerifyCodeCountStore {

    private static final String INCR_AND_EXPIRE =
            "local n = redis.call('INCR', KEYS[1]) if n == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end ";

    private static final String READ_COUNT = "local current = tonumber(redis.call('GET', KEYS[1]) or '0') ";

    private static final DefaultRedisScript<Long> INCR_SCRIPT =
            new DefaultRedisScript<>(INCR_AND_EXPIRE + "return n", Long.class);

    private static final DefaultRedisScript<Long> TRY_INCR_SCRIPT = new DefaultRedisScript<>(
            READ_COUNT + "if current >= tonumber(ARGV[2]) then return 0 end " + INCR_AND_EXPIRE + "return 1",
            Long.class);

    private static final DefaultRedisScript<Long> DECR_SCRIPT = new DefaultRedisScript<>(
            READ_COUNT + "if current <= 0 then return 0 end return redis.call('DECR', KEYS[1])", Long.class);

    private final StringRedisTemplate redis;

    /**
     * 构造 Redis 计数存储。
     *
     * @param redis Redis 模板
     */
    public RedisVerifyCodeCountAccess(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public int readCount(String key) {
        String raw = redis.opsForValue().get(key);
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        return Integer.parseInt(raw);
    }

    @Override
    public int incrementCount(String key, int ttlSeconds) {
        Long next = redis.execute(INCR_SCRIPT, List.of(key), Integer.toString(ttlSeconds));
        if (next == null) {
            throw new IllegalStateException("redis increment failed");
        }
        return next.intValue();
    }

    @Override
    public boolean tryIncrement(String key, int ttlSeconds, int limit) {
        Long reserved =
                redis.execute(TRY_INCR_SCRIPT, List.of(key), Integer.toString(ttlSeconds), Integer.toString(limit));
        if (reserved == null) {
            throw new IllegalStateException("redis reserve failed");
        }
        return reserved == 1L;
    }

    @Override
    public void decrement(String key) {
        Long next = redis.execute(DECR_SCRIPT, List.of(key));
        if (next == null) {
            throw new IllegalStateException("redis rollback failed");
        }
    }
}
