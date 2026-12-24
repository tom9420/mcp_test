package com.gameapi.boot.api.support;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;
import com.gameapi.user.model.dto.VerifyTokenRecordDTO;
import com.gameapi.user.service.PasswordProofStore;
import com.gameapi.user.service.VerifyCodeCountStore;
import com.gameapi.user.service.VerifyCodeCurrentStore;
import com.gameapi.user.service.VerifyCodeKeys;
import com.gameapi.user.service.VerifyCodeStore;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 测试用内存验证码存储。条目带过期时刻，仅用于无 Redis 的接口测试。 */
public final class InMemoryVerifyCodeStore
        implements VerifyCodeStore, VerifyCodeCountStore, VerifyCodeCurrentStore, PasswordProofStore {

    private final Map<String, TimedValue> values = new ConcurrentHashMap<>();

    private final Map<String, VerifyCodeRecordDTO> records = new ConcurrentHashMap<>();

    private final Map<String, String> requestIndex = new ConcurrentHashMap<>();

    private final Map<String, VerifyTokenRecordDTO> tokens = new ConcurrentHashMap<>();

    private volatile boolean available = true;

    /** 标记存储不可用。 */
    public void markUnavailable() {
        available = false;
    }

    /** 清空并恢复可用。 */
    public void reset() {
        values.clear();
        records.clear();
        requestIndex.clear();
        tokens.clear();
        available = true;
    }

    /** 仅清除发码冷却，保留验证码与 verifyToken。 */
    public void clearCooldown() {
        values.keySet().removeIf(key -> key.contains(":cd:"));
    }

    @Override
    public boolean tryLock(VerifyCodeChannel channel, String targetKey, String lockToken, int ttlSeconds) {
        ping();
        String key = VerifyCodeKeys.lock(channel, targetKey);
        purge(key);
        TimedValue previous = values.putIfAbsent(key, TimedValue.of(lockToken, ttlSeconds));
        return previous == null;
    }

    @Override
    public void unlock(VerifyCodeChannel channel, String targetKey, String lockToken) {
        String key = VerifyCodeKeys.lock(channel, targetKey);
        TimedValue current = values.get(key);
        if (current != null && lockToken.equals(current.value)) {
            values.remove(key);
        }
    }

    @Override
    public boolean coolingDown(VerifyCodeChannel channel, String targetKey) {
        ping();
        String key = VerifyCodeKeys.cooldown(channel, targetKey);
        purge(key);
        return values.containsKey(key);
    }

    @Override
    public int readCount(String key) {
        ping();
        purge(key);
        TimedValue current = values.get(key);
        return current == null ? 0 : Integer.parseInt(current.value);
    }

    @Override
    public void saveIssuedCode(
            VerifyCodeRecordDTO record, VerifyCodeChannel channel, int ttlSeconds, int cooldownSeconds) {
        ping();
        String currentKey = VerifyCodeKeys.current(channel, record.getTargetKey());
        VerifyCodeRecordDTO previous = records.remove(currentKey);
        if (previous != null) {
            requestIndex.remove(previous.getCodeRequestId());
        }
        records.put(currentKey, record);
        requestIndex.put(record.getCodeRequestId(), currentKey);
        values.put(VerifyCodeKeys.cooldown(channel, record.getTargetKey()), TimedValue.of("1", cooldownSeconds));
        values.put(currentKey, TimedValue.of(record.getCodeRequestId(), ttlSeconds));
    }

    @Override
    public VerifyCodeRecordDTO findByRequestId(String codeRequestId) {
        ping();
        String currentKey = requestIndex.get(codeRequestId);
        if (currentKey == null) {
            return null;
        }
        purge(currentKey);
        if (!values.containsKey(currentKey)) {
            requestIndex.remove(codeRequestId);
            records.remove(currentKey);
            return null;
        }
        VerifyCodeRecordDTO record = records.get(currentKey);
        if (record == null || !codeRequestId.equals(record.getCodeRequestId())) {
            return null;
        }
        return record;
    }

    @Override
    public VerifyCodeRecordDTO findCurrent(VerifyCodeChannel channel, String targetKey) {
        ping();
        String currentKey = VerifyCodeKeys.current(channel, targetKey);
        purge(currentKey);
        if (!values.containsKey(currentKey)) {
            records.remove(currentKey);
            return null;
        }
        return records.get(currentKey);
    }

    @Override
    public int incrementFail(VerifyCodeRecordDTO record, VerifyCodeChannel channel, int maxFail) {
        ping();
        String currentKey = VerifyCodeKeys.current(channel, record.getTargetKey());
        VerifyCodeRecordDTO current = records.get(currentKey);
        if (current == null || !record.getCodeRequestId().equals(current.getCodeRequestId())) {
            return -1;
        }
        int fails = current.getFailCount() + 1;
        if (fails >= maxFail) {
            consumeCode(current, channel);
            return fails;
        }
        records.put(
                currentKey,
                VerifyCodeRecordDTO.builder()
                        .codeRequestId(current.getCodeRequestId())
                        .codeHash(current.getCodeHash())
                        .failCount(fails)
                        .scene(current.getScene())
                        .targetKey(current.getTargetKey())
                        .build());
        return fails;
    }

    @Override
    public synchronized boolean consumeCode(VerifyCodeRecordDTO record, VerifyCodeChannel channel) {
        String currentKey = VerifyCodeKeys.current(channel, record.getTargetKey());
        VerifyCodeRecordDTO current = records.get(currentKey);
        if (current == null || !record.getCodeRequestId().equals(current.getCodeRequestId())) {
            return false;
        }
        records.remove(currentKey);
        requestIndex.remove(record.getCodeRequestId());
        values.remove(currentKey);
        return true;
    }

    @Override
    public synchronized int incrementCount(String key, int ttlSeconds) {
        ping();
        purge(key);
        TimedValue current = values.get(key);
        int next = current == null ? 1 : Integer.parseInt(current.value) + 1;
        values.put(key, TimedValue.of(Integer.toString(next), ttlSeconds));
        return next;
    }

    @Override
    public synchronized boolean tryIncrement(String key, int ttlSeconds, int limit) {
        ping();
        purge(key);
        TimedValue current = values.get(key);
        int value = current == null ? 0 : Integer.parseInt(current.value);
        if (value >= limit) {
            return false;
        }
        values.put(key, TimedValue.of(Integer.toString(value + 1), ttlSeconds));
        return true;
    }

    @Override
    public synchronized void decrement(String key) {
        ping();
        purge(key);
        TimedValue current = values.get(key);
        if (current == null) {
            return;
        }
        int value = Integer.parseInt(current.value);
        if (value <= 1) {
            values.remove(key);
            return;
        }
        values.put(key, TimedValue.until(Integer.toString(value - 1), current.expiresAt));
    }

    @Override
    public void saveVerifyToken(String tokenHash, VerifyTokenRecordDTO record, int ttlSeconds) {
        ping();
        String key = VerifyCodeKeys.verifyToken(tokenHash);
        tokens.put(key, record);
        values.put(key, TimedValue.of(record.getScene(), ttlSeconds));
    }

    @Override
    public synchronized boolean consumeVerifyToken(String tokenHash, String scene, String targetKey) {
        ping();
        String key = VerifyCodeKeys.verifyToken(tokenHash);
        purge(key);
        if (!values.containsKey(key)) {
            tokens.remove(key);
            return false;
        }
        VerifyTokenRecordDTO record = tokens.get(key);
        if (record == null || record.isUsed()) {
            return false;
        }
        if (!scene.equals(record.getScene()) || !targetKey.equals(record.getTargetKey())) {
            return false;
        }
        tokens.remove(key);
        values.remove(key);
        return true;
    }

    @Override
    public void ping() {
        if (!available) {
            throw new IllegalStateException("memory verify code store unavailable");
        }
    }

    private void purge(String key) {
        TimedValue current = values.get(key);
        if (current != null && current.expired()) {
            values.remove(key);
        }
    }

    private static final class TimedValue {
        private final String value;
        private final Instant expiresAt;

        private TimedValue(String value, Instant expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }

        private static TimedValue of(String value, int ttlSeconds) {
            return new TimedValue(value, Instant.now().plusSeconds(ttlSeconds));
        }

        private static TimedValue until(String value, Instant expiresAt) {
            return new TimedValue(value, expiresAt);
        }

        private boolean expired() {
            return Instant.now().isAfter(expiresAt);
        }
    }
}
