package com.gameapi.user.service;

/** 验证码频控计数存储。实现必须带 TTL。 */
public interface VerifyCodeCountStore {

    /**
     * 读取计数，缺失视为 0。
     *
     * @param key 计数键
     * @return 当前计数
     */
    int readCount(String key);

    /**
     * 成功发送后递增带 TTL 的计数。
     *
     * @param key 计数键
     * @param ttlSeconds TTL
     * @return 递增后的值
     */
    int incrementCount(String key, int ttlSeconds);

    /**
     * 在未达上限时原子预占一次计数。
     *
     * @param key 计数键
     * @param ttlSeconds TTL
     * @param limit 上限
     * @return 预占成功时返回 true
     */
    boolean tryIncrement(String key, int ttlSeconds, int limit);

    /**
     * 发送失败时回滚一次预占计数。
     *
     * @param key 计数键
     */
    void decrement(String key);
}
