package com.gameapi.user.service;

/** 第三方授权码与 state 的一次性消费存储。 */
public interface OauthAuthCodeStore {

    /**
     * 原子消费授权码与 state。任一已使用则失败。
     *
     * @param codeHash 授权码哈希
     * @param stateHash state 哈希
     * @return 首次消费成功时返回 true
     */
    boolean consumeOnce(String codeHash, String stateHash);

    /** 探测存储可用。失败时抛出运行时异常。 */
    void ping();
}
