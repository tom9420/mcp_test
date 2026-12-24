package com.gameapi.user.service;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;
import com.gameapi.user.model.dto.VerifyTokenRecordDTO;

/** 验证码存储。实现必须带 TTL，禁止无界内存集合。 */
public interface VerifyCodeStore {

    /**
     * 尝试获取目标短锁。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @param lockToken 持有者
     * @param ttlSeconds 锁 TTL
     * @return 获得锁时返回 true
     */
    boolean tryLock(VerifyCodeChannel channel, String targetKey, String lockToken, int ttlSeconds);

    /**
     * 仅当持有者匹配时释放锁。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @param lockToken 持有者
     */
    void unlock(VerifyCodeChannel channel, String targetKey, String lockToken);

    /**
     * 目标是否仍在冷却。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @return 冷却中返回 true
     */
    boolean coolingDown(VerifyCodeChannel channel, String targetKey);

    /**
     * 成功发送后写入新码并覆盖旧码，同时写入冷却。
     *
     * @param record 新验证码
     * @param channel 通道
     * @param ttlSeconds 验证码 TTL
     * @param cooldownSeconds 冷却 TTL
     */
    void saveIssuedCode(VerifyCodeRecordDTO record, VerifyCodeChannel channel, int ttlSeconds, int cooldownSeconds);

    /**
     * 按请求号读取当前验证码。
     *
     * @param codeRequestId 请求号
     * @return 记录，不存在时返回 null
     */
    VerifyCodeRecordDTO findByRequestId(String codeRequestId);

    /**
     * 原子增加错误次数，达到上限后删除验证码。
     *
     * @param record 当前记录
     * @param channel 通道
     * @param maxFail 作废次数
     * @return 增加后的错误次数，记录已失效时返回 -1
     */
    int incrementFail(VerifyCodeRecordDTO record, VerifyCodeChannel channel, int maxFail);

    /**
     * 校验成功后删除验证码。同一请求号仅第一次消费成功。
     *
     * @param record 当前记录
     * @param channel 通道
     * @return 本次消费成功时返回 true
     */
    boolean consumeCode(VerifyCodeRecordDTO record, VerifyCodeChannel channel);

    /**
     * 保存未使用的校验令牌。
     *
     * @param tokenHash 令牌哈希
     * @param record 绑定记录
     * @param ttlSeconds TTL
     */
    void saveVerifyToken(String tokenHash, VerifyTokenRecordDTO record, int ttlSeconds);

    /**
     * 一次性消费校验令牌。场景与目标必须匹配且尚未使用。
     *
     * @param tokenHash 令牌哈希
     * @param scene 期望场景
     * @param targetKey 期望规范化目标
     * @return 本次消费成功时返回 true
     */
    boolean consumeVerifyToken(String tokenHash, String scene, String targetKey);

    /**
     * 探测存储是否可用。不可用时抛出运行时异常。
     */
    void ping();
}
