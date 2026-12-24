package com.gameapi.user.redis;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;
import com.gameapi.user.model.dto.VerifyTokenRecordDTO;
import com.gameapi.user.service.VerifyCodeKeys;
import com.gameapi.user.service.VerifyCodeStore;
import java.time.Duration;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/** 基于 Redis 的验证码存储。全部键带前缀和 TTL。 */
public final class RedisVerifyCodeAccess implements VerifyCodeStore {

    private static final String FIELD_REQUEST = "requestId";

    private static final String FIELD_HASH = "codeHash";

    private static final String FIELD_FAIL = "failCount";

    private static final String FIELD_SCENE = "scene";

    private static final String FIELD_TARGET = "targetKey";

    private static final String FIELD_USED = "used";

    private static final String PING_FAILED = "redis ping failed";

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private static final DefaultRedisScript<Long> CONSUME_SCRIPT = new DefaultRedisScript<>(
            "local current = redis.call('GET', KEYS[1]) "
                    + "if not current then return 0 end "
                    + "local requestId = redis.call('HGET', current, 'requestId') "
                    + "if requestId ~= ARGV[1] then return 0 end "
                    + "redis.call('DEL', current) redis.call('DEL', KEYS[1]) "
                    + "return 1",
            Long.class);

    private static final DefaultRedisScript<Long> CONSUME_TOKEN_SCRIPT = new DefaultRedisScript<>(
            "local scene = redis.call('HGET', KEYS[1], 'scene') "
                    + "if not scene then return 0 end "
                    + "if scene ~= ARGV[1] then return 0 end "
                    + "local target = redis.call('HGET', KEYS[1], 'targetKey') "
                    + "if target ~= ARGV[2] then return 0 end "
                    + "local used = redis.call('HGET', KEYS[1], 'used') "
                    + "if used == 'true' then return 0 end "
                    + "redis.call('DEL', KEYS[1]) "
                    + "return 1",
            Long.class);

    private static final DefaultRedisScript<Long> FAIL_SCRIPT = new DefaultRedisScript<>(
            "local current = redis.call('HGET', KEYS[1], 'requestId') "
                    + "if current ~= ARGV[1] then return -1 end "
                    + "local fails = redis.call('HINCRBY', KEYS[1], 'failCount', 1) "
                    + "if fails >= tonumber(ARGV[2]) then "
                    + "redis.call('DEL', KEYS[1]) redis.call('DEL', KEYS[2]) end "
                    + "return fails",
            Long.class);

    private final StringRedisTemplate redis;

    /**
     * 构造 Redis 存储。
     *
     * @param redis Redis 模板
     */
    public RedisVerifyCodeAccess(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public boolean tryLock(VerifyCodeChannel channel, String targetKey, String lockToken, int ttlSeconds) {
        Boolean locked = redis.opsForValue()
                .setIfAbsent(VerifyCodeKeys.lock(channel, targetKey), lockToken, Duration.ofSeconds(ttlSeconds));
        return Boolean.TRUE.equals(locked);
    }

    @Override
    public void unlock(VerifyCodeChannel channel, String targetKey, String lockToken) {
        redis.execute(UNLOCK_SCRIPT, List.of(VerifyCodeKeys.lock(channel, targetKey)), lockToken);
    }

    @Override
    public boolean coolingDown(VerifyCodeChannel channel, String targetKey) {
        Boolean exists = redis.hasKey(VerifyCodeKeys.cooldown(channel, targetKey));
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public void saveIssuedCode(
            VerifyCodeRecordDTO record, VerifyCodeChannel channel, int ttlSeconds, int cooldownSeconds) {
        String currentKey = VerifyCodeKeys.current(channel, record.getTargetKey());
        String previousId = (String) redis.opsForHash().get(currentKey, FIELD_REQUEST);
        if (previousId != null && !previousId.isBlank()) {
            redis.delete(VerifyCodeKeys.request(previousId));
        }
        redis.opsForHash().put(currentKey, FIELD_REQUEST, record.getCodeRequestId());
        redis.opsForHash().put(currentKey, FIELD_HASH, record.getCodeHash());
        redis.opsForHash().put(currentKey, FIELD_FAIL, Integer.toString(record.getFailCount()));
        redis.opsForHash().put(currentKey, FIELD_SCENE, record.getScene());
        redis.opsForHash().put(currentKey, FIELD_TARGET, record.getTargetKey());
        redis.expire(currentKey, Duration.ofSeconds(ttlSeconds));
        String requestKey = VerifyCodeKeys.request(record.getCodeRequestId());
        redis.opsForValue().set(requestKey, currentKey, Duration.ofSeconds(ttlSeconds));
        redis.opsForValue()
                .set(
                        VerifyCodeKeys.cooldown(channel, record.getTargetKey()),
                        record.getCodeRequestId(),
                        Duration.ofSeconds(cooldownSeconds));
    }

    @Override
    public VerifyCodeRecordDTO findByRequestId(String codeRequestId) {
        String currentKey = redis.opsForValue().get(VerifyCodeKeys.request(codeRequestId));
        if (currentKey == null) {
            return null;
        }
        String requestId = (String) redis.opsForHash().get(currentKey, FIELD_REQUEST);
        if (requestId == null || !requestId.equals(codeRequestId)) {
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

    @Override
    public int incrementFail(VerifyCodeRecordDTO record, VerifyCodeChannel channel, int maxFail) {
        Long fails = redis.execute(
                FAIL_SCRIPT,
                List.of(
                        VerifyCodeKeys.current(channel, record.getTargetKey()),
                        VerifyCodeKeys.request(record.getCodeRequestId())),
                record.getCodeRequestId(),
                Integer.toString(maxFail));
        return fails == null ? -1 : fails.intValue();
    }

    @Override
    public boolean consumeCode(VerifyCodeRecordDTO record, VerifyCodeChannel channel) {
        Long consumed = redis.execute(
                CONSUME_SCRIPT, List.of(VerifyCodeKeys.request(record.getCodeRequestId())), record.getCodeRequestId());
        return consumed != null && consumed == 1L;
    }

    @Override
    public void saveVerifyToken(String tokenHash, VerifyTokenRecordDTO record, int ttlSeconds) {
        String key = VerifyCodeKeys.verifyToken(tokenHash);
        redis.opsForHash().put(key, FIELD_SCENE, record.getScene());
        redis.opsForHash().put(key, FIELD_TARGET, record.getTargetKey());
        redis.opsForHash().put(key, FIELD_USED, Boolean.toString(record.isUsed()));
        redis.expire(key, Duration.ofSeconds(ttlSeconds));
    }

    @Override
    public boolean consumeVerifyToken(String tokenHash, String scene, String targetKey) {
        Long consumed =
                redis.execute(CONSUME_TOKEN_SCRIPT, List.of(VerifyCodeKeys.verifyToken(tokenHash)), scene, targetKey);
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
