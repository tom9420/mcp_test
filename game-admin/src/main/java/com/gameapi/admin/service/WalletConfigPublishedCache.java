package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.WalletConfigRecord;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

/** 钱包配置的有界本地缓存。 */
public final class WalletConfigPublishedCache {

    private static final String CATALOG_KEY = "published";

    private static final int MAXIMUM_SIZE = 1;

    private static final int EXPIRE_SECONDS = 30;

    private final Cache<String, List<WalletConfigRecord>> cache;

    /** 创建容量为 1、写入后 30 秒过期的缓存。 */
    public WalletConfigPublishedCache() {
        this.cache = Caffeine.newBuilder()
                .maximumSize(MAXIMUM_SIZE)
                .expireAfterWrite(Duration.ofSeconds(EXPIRE_SECONDS))
                .build();
    }

    /**
     * 读取缓存中的已发布行；未命中时加载并写入。
     *
     * @param loader 未命中加载
     * @return 配置行
     */
    public List<WalletConfigRecord> getOrLoad(Supplier<List<WalletConfigRecord>> loader) {
        return cache.get(CATALOG_KEY, key -> List.copyOf(loader.get()));
    }

    /** 发布成功后失效缓存。 */
    public void invalidate() {
        cache.invalidateAll();
    }
}
