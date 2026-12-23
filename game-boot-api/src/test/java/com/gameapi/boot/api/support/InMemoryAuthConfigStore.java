package com.gameapi.boot.api.support;

import com.gameapi.admin.enums.AuthConfigKey;
import com.gameapi.admin.model.dto.AuthConfigRecord;
import com.gameapi.admin.service.AuthConfigStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** 测试用内存登录注册配置存储。 */
public final class InMemoryAuthConfigStore implements AuthConfigStore {

    private final Map<String, AuthConfigRecord> rows = new ConcurrentHashMap<>();

    /** 写入目录默认值。 */
    public InMemoryAuthConfigStore() {
        ensureSeed();
    }

    /** 恢复目录默认值，避免用例互相污染。 */
    public void reset() {
        rows.clear();
        ensureSeed();
    }

    @Override
    public void ensureSeed() {
        for (AuthConfigKey key : AuthConfigKey.values()) {
            rows.putIfAbsent(key.key(), seed(key, key.defaultValue(), 1));
        }
    }

    @Override
    public List<AuthConfigRecord> findByKeys(List<String> configKeys) {
        List<AuthConfigRecord> found = new ArrayList<>();
        if (configKeys == null) {
            return List.of();
        }
        for (String configKey : configKeys) {
            AuthConfigRecord row = rows.get(configKey);
            if (row != null) {
                found.add(row);
            }
        }
        return List.copyOf(found);
    }

    @Override
    public Optional<AuthConfigRecord> findByKey(String configKey) {
        return Optional.ofNullable(rows.get(configKey));
    }

    @Override
    public synchronized int publish(String configKey, String configValue) {
        AuthConfigRecord versionRow = rows.get(AuthConfigKey.CONFIG_VERSION.key());
        int nextVersion = Integer.parseInt(versionRow.getConfigValue()) + 1;
        AuthConfigKey key = AuthConfigKey.fromKey(configKey);
        rows.put(configKey, seed(key, configValue, nextVersion));
        rows.put(
                AuthConfigKey.CONFIG_VERSION.key(),
                seed(AuthConfigKey.CONFIG_VERSION, Integer.toString(nextVersion), nextVersion));
        return nextVersion;
    }

    @Override
    public synchronized <T> T inPublishLock(Supplier<T> action) {
        return action.get();
    }

    private static AuthConfigRecord seed(AuthConfigKey key, String value, int version) {
        return AuthConfigRecord.builder()
                .configKey(key.key())
                .configValue(value)
                .valueType(key.valueType().name())
                .readonly(key.readonly())
                .configVersion(version)
                .build();
    }
}
