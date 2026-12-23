package com.gameapi.user.redis;

import com.gameapi.user.service.VerifyCodeCountStore;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/** 基于 Redis 的验证码频控计数。键带 TTL。 */
public final class RedisVerifyCodeCountAccess implements VerifyCodeCountStore {

    private static final DefaultRedisScript<Long> INCR_SCRIPT = new DefaultRedisScript<>(
            "local n = redis.call('INCR', KEYS[1]) "
                    + "if n == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end "
                    + "return n",
            Long.class);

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
        return next == null ? 0 : next.intValue();
    }
}
