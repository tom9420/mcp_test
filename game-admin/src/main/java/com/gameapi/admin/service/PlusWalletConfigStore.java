package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.gameapi.admin.constant.WalletAdminLimits;
import com.gameapi.admin.enums.WalletConfigKey;
import com.gameapi.admin.mapper.WalletConfigMapper;
import com.gameapi.admin.model.dto.WalletConfigRecord;
import com.gameapi.admin.model.entity.WalletConfigEntity;
import com.gameapi.common.util.UtcTimes;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 持久化钱包配置。 */
public final class PlusWalletConfigStore implements WalletConfigStore {

    private static final String VERSION_MISSING = "wallet config version missing";

    private final WalletConfigMapper walletConfigMapper;
    private final TransactionTemplate transactionTemplate;

    /**
     * 构造配置存储。
     *
     * @param walletConfigMapper 配置 Mapper
     * @param transactionTemplate 事务模板
     */
    public PlusWalletConfigStore(WalletConfigMapper walletConfigMapper, TransactionTemplate transactionTemplate) {
        this.walletConfigMapper = walletConfigMapper;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void ensureSeed() {
        LocalDateTime now = utcNow();
        for (WalletConfigKey key : WalletConfigKey.values()) {
            if (walletConfigMapper.selectById(key.key()) != null) {
                continue;
            }
            walletConfigMapper.insert(seedEntity(key, now));
        }
    }

    @Override
    public List<WalletConfigRecord> findByKeys(List<String> configKeys) {
        if (configKeys == null || configKeys.isEmpty()) {
            return List.of();
        }
        List<WalletConfigEntity> rows = walletConfigMapper.selectList(new LambdaQueryWrapper<WalletConfigEntity>()
                .in(WalletConfigEntity::getConfigKey, configKeys)
                .select(
                        WalletConfigEntity::getConfigKey,
                        WalletConfigEntity::getConfigValue,
                        WalletConfigEntity::getValueType,
                        WalletConfigEntity::getReadonlyFlag,
                        WalletConfigEntity::getConfigVersion));
        List<WalletConfigRecord> records = new ArrayList<>();
        for (WalletConfigEntity row : rows) {
            records.add(toRecord(row));
        }
        return List.copyOf(records);
    }

    @Override
    public Optional<WalletConfigRecord> findByKey(String configKey) {
        WalletConfigEntity row = walletConfigMapper.selectOne(new LambdaQueryWrapper<WalletConfigEntity>()
                .eq(WalletConfigEntity::getConfigKey, configKey)
                .select(
                        WalletConfigEntity::getConfigKey,
                        WalletConfigEntity::getConfigValue,
                        WalletConfigEntity::getValueType,
                        WalletConfigEntity::getReadonlyFlag,
                        WalletConfigEntity::getConfigVersion));
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(toRecord(row));
    }

    @Override
    public int publish(String configKey, String configValue) {
        return publishInTx(configKey, configValue);
    }

    @Override
    public <T> T inPublishLock(Supplier<T> action) {
        T result = transactionTemplate.execute(status -> {
            WalletConfigEntity locked = walletConfigMapper.lockByKey(WalletConfigKey.CONFIG_VERSION.key());
            if (locked == null) {
                throw new IllegalStateException(VERSION_MISSING);
            }
            return action.get();
        });
        if (result == null) {
            throw new IllegalStateException("wallet config publish returned empty result");
        }
        return result;
    }

    private int publishInTx(String configKey, String configValue) {
        WalletConfigRecord currentVersion = findByKey(WalletConfigKey.CONFIG_VERSION.key())
                .orElseThrow(() -> new IllegalStateException(VERSION_MISSING));
        int nextVersion = Integer.parseInt(currentVersion.getConfigValue()) + 1;
        LocalDateTime now = utcNow();
        walletConfigMapper.update(
                null,
                new LambdaUpdateWrapper<WalletConfigEntity>()
                        .eq(WalletConfigEntity::getConfigKey, configKey)
                        .set(WalletConfigEntity::getConfigValue, configValue)
                        .set(WalletConfigEntity::getConfigVersion, nextVersion)
                        .set(WalletConfigEntity::getUpdatedAt, now));
        String versionText = Integer.toString(nextVersion);
        walletConfigMapper.update(
                null,
                new LambdaUpdateWrapper<WalletConfigEntity>()
                        .eq(WalletConfigEntity::getConfigKey, WalletConfigKey.CONFIG_VERSION.key())
                        .set(WalletConfigEntity::getConfigValue, versionText)
                        .set(WalletConfigEntity::getConfigVersion, nextVersion)
                        .set(WalletConfigEntity::getUpdatedAt, now));
        return nextVersion;
    }

    private static WalletConfigEntity seedEntity(WalletConfigKey key, LocalDateTime now) {
        WalletConfigEntity entity = new WalletConfigEntity();
        entity.setConfigKey(key.key());
        entity.setConfigValue(key.defaultValue());
        entity.setValueType(key.valueType().name());
        entity.setReadonlyFlag(key.readonly() ? WalletAdminLimits.READONLY_YES : 0);
        entity.setConfigVersion(1);
        entity.setUpdatedAt(now);
        return entity;
    }

    private static WalletConfigRecord toRecord(WalletConfigEntity row) {
        return WalletConfigRecord.builder()
                .configKey(row.getConfigKey())
                .configValue(row.getConfigValue())
                .valueType(row.getValueType())
                .readonly(row.getReadonlyFlag() != null && row.getReadonlyFlag() == WalletAdminLimits.READONLY_YES)
                .configVersion(row.getConfigVersion() == null ? 1 : row.getConfigVersion())
                .build();
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
