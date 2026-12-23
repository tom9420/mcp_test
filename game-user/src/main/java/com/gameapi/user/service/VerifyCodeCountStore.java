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
}
