package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.gameapi.admin.enums.AuthConfigKey;
import com.gameapi.admin.mapper.AuthConfigMapper;
import com.gameapi.admin.model.dto.AuthConfigRecord;
import com.gameapi.admin.model.entity.AuthConfigEntity;
import com.gameapi.common.util.UtcTimes;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 持久化登录注册配置。 */
public final class PlusAuthConfigStore implements AuthConfigStore {

    private static final int READONLY_YES = 1;

    private static final String VERSION_MISSING = "auth config version missing";

    private final AuthConfigMapper authConfigMapper;
    private final TransactionTemplate transactionTemplate;

    /**
     * 构造配置存储。
     *
     * @param authConfigMapper 配置 Mapper
     * @param transactionTemplate 事务模板
     */
    public PlusAuthConfigStore(AuthConfigMapper authConfigMapper, TransactionTemplate transactionTemplate) {
        this.authConfigMapper = authConfigMapper;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void ensureSeed() {
        LocalDateTime now = utcNow();
        for (AuthConfigKey key : AuthConfigKey.values()) {
            if (authConfigMapper.selectById(key.key()) != null) {
                continue;
            }
            authConfigMapper.insert(seedEntity(key, now));
        }
    }

    @Override
    public List<AuthConfigRecord> findByKeys(List<String> configKeys) {
        if (configKeys == null || configKeys.isEmpty()) {
            return List.of();
        }
        List<AuthConfigEntity> rows = authConfigMapper.selectList(new LambdaQueryWrapper<AuthConfigEntity>()
                .in(AuthConfigEntity::getConfigKey, configKeys)
                .select(
                        AuthConfigEntity::getConfigKey,
                        AuthConfigEntity::getConfigValue,
                        AuthConfigEntity::getValueType,
                        AuthConfigEntity::getReadonlyFlag,
                        AuthConfigEntity::getConfigVersion));
        List<AuthConfigRecord> records = new ArrayList<>();
        for (AuthConfigEntity row : rows) {
            records.add(toRecord(row));
        }
        return List.copyOf(records);
    }

    @Override
    public Optional<AuthConfigRecord> findByKey(String configKey) {
        AuthConfigEntity row = authConfigMapper.selectOne(new LambdaQueryWrapper<AuthConfigEntity>()
                .eq(AuthConfigEntity::getConfigKey, configKey)
                .select(
                        AuthConfigEntity::getConfigKey,
                        AuthConfigEntity::getConfigValue,
                        AuthConfigEntity::getValueType,
                        AuthConfigEntity::getReadonlyFlag,
                        AuthConfigEntity::getConfigVersion));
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
            AuthConfigEntity locked = authConfigMapper.lockByKey(AuthConfigKey.CONFIG_VERSION.key());
            if (locked == null) {
                throw new IllegalStateException(VERSION_MISSING);
            }
            return action.get();
        });
        if (result == null) {
            throw new IllegalStateException("auth config publish returned empty result");
        }
        return result;
    }

    private int publishInTx(String configKey, String configValue) {
        AuthConfigRecord currentVersion = findByKey(AuthConfigKey.CONFIG_VERSION.key())
                .orElseThrow(() -> new IllegalStateException(VERSION_MISSING));
        int nextVersion = Integer.parseInt(currentVersion.getConfigValue()) + 1;
        LocalDateTime now = utcNow();
        authConfigMapper.update(
                null,
                new LambdaUpdateWrapper<AuthConfigEntity>()
                        .eq(AuthConfigEntity::getConfigKey, configKey)
                        .set(AuthConfigEntity::getConfigValue, configValue)
                        .set(AuthConfigEntity::getConfigVersion, nextVersion)
                        .set(AuthConfigEntity::getUpdatedAt, now));
        String versionText = Integer.toString(nextVersion);
        authConfigMapper.update(
                null,
                new LambdaUpdateWrapper<AuthConfigEntity>()
                        .eq(AuthConfigEntity::getConfigKey, AuthConfigKey.CONFIG_VERSION.key())
                        .set(AuthConfigEntity::getConfigValue, versionText)
                        .set(AuthConfigEntity::getConfigVersion, nextVersion)
                        .set(AuthConfigEntity::getUpdatedAt, now));
        return nextVersion;
    }

    private static AuthConfigEntity seedEntity(AuthConfigKey key, LocalDateTime now) {
        AuthConfigEntity entity = new AuthConfigEntity();
        entity.setConfigKey(key.key());
        entity.setConfigValue(key.defaultValue());
        entity.setValueType(key.valueType().name());
        entity.setReadonlyFlag(key.readonly() ? READONLY_YES : 0);
        entity.setConfigVersion(1);
        entity.setUpdatedAt(now);
        return entity;
    }

    private static AuthConfigRecord toRecord(AuthConfigEntity row) {
        return AuthConfigRecord.builder()
                .configKey(row.getConfigKey())
                .configValue(row.getConfigValue())
                .valueType(row.getValueType())
                .readonly(row.getReadonlyFlag() != null && row.getReadonlyFlag() == READONLY_YES)
                .configVersion(row.getConfigVersion() == null ? 1 : row.getConfigVersion())
                .build();
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
