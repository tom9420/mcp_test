package com.gameapi.boot.api.support;

import com.gameapi.admin.enums.WalletConfigKey;
import com.gameapi.admin.model.dto.WalletConfigRecord;
import com.gameapi.admin.service.WalletConfigStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** 测试用内存钱包配置存储。 */
public final class InMemoryWalletConfigStore implements WalletConfigStore {

    private final Map<String, WalletConfigRecord> rows = new ConcurrentHashMap<>();

    /** 写入目录默认值。 */
    public InMemoryWalletConfigStore() {
        ensureSeed();
    }

    /** 恢复目录默认值，避免用例互相污染。 */
    public void reset() {
        rows.clear();
        ensureSeed();
    }

    @Override
    public void ensureSeed() {
        for (WalletConfigKey key : WalletConfigKey.values()) {
            rows.putIfAbsent(key.key(), seed(key, key.defaultValue(), 1));
        }
    }

    @Override
    public List<WalletConfigRecord> findByKeys(List<String> configKeys) {
        List<WalletConfigRecord> found = new ArrayList<>();
        if (configKeys == null) {
            return List.of();
        }
        for (String configKey : configKeys) {
            WalletConfigRecord row = rows.get(configKey);
            if (row != null) {
                found.add(row);
            }
        }
        return List.copyOf(found);
    }

    @Override
    public Optional<WalletConfigRecord> findByKey(String configKey) {
        return Optional.ofNullable(rows.get(configKey));
    }

    @Override
    public synchronized int publish(String configKey, String configValue) {
        WalletConfigRecord versionRow = rows.get(WalletConfigKey.CONFIG_VERSION.key());
        int nextVersion = Integer.parseInt(versionRow.getConfigValue()) + 1;
        WalletConfigKey key = WalletConfigKey.fromKey(configKey);
        rows.put(configKey, seed(key, configValue, nextVersion));
        rows.put(
                WalletConfigKey.CONFIG_VERSION.key(),
                seed(WalletConfigKey.CONFIG_VERSION, Integer.toString(nextVersion), nextVersion));
        return nextVersion;
    }

    @Override
    public synchronized <T> T inPublishLock(Supplier<T> action) {
        return action.get();
    }

    private static WalletConfigRecord seed(WalletConfigKey key, String value, int version) {
        return WalletConfigRecord.builder()
                .configKey(key.key())
                .configValue(value)
                .valueType(key.valueType().name())
                .readonly(key.readonly())
                .configVersion(version)
                .build();
    }
}
