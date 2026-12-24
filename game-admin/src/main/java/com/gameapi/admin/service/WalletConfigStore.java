package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.WalletConfigRecord;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** 钱包配置存储。 */
public interface WalletConfigStore {

    /**
     * 补齐缺失的目录种子。
     */
    void ensureSeed();

    /**
     * 按目录键集合读取当前配置。
     *
     * @param configKeys 配置键
     * @return 配置行
     */
    List<WalletConfigRecord> findByKeys(List<String> configKeys);

    /**
     * 按配置键读取一行。
     *
     * @param configKey 配置键
     * @return 配置行
     */
    Optional<WalletConfigRecord> findByKey(String configKey);

    /**
     * 发布一个可写键，并提升配置版本。
     *
     * @param configKey 配置键
     * @param configValue 新值
     * @return 发布后的版本
     */
    int publish(String configKey, String configValue);

    /**
     * 在版本行锁与同一事务内执行发布动作。
     *
     * @param action 锁内动作
     * @param <T> 返回类型
     * @return 动作结果
     */
    <T> T inPublishLock(Supplier<T> action);
}
