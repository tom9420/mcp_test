package com.gameapi.user.service;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;

/** 设密路径消费的验证码与校验令牌。 */
public interface PasswordProofStore {

    /**
     * 按通道与规范化目标读取当前验证码。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @return 记录，不存在时返回 null
     */
    VerifyCodeRecordDTO findCurrent(VerifyCodeChannel channel, String targetKey);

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
     * 一次性消费校验令牌。场景与目标必须匹配且尚未使用。
     *
     * @param tokenHash 令牌哈希
     * @param scene 期望场景
     * @param targetKey 期望规范化目标
     * @return 本次消费成功时返回 true
     */
    boolean consumeVerifyToken(String tokenHash, String scene, String targetKey);

    /** 探测存储是否可用。不可用时抛出运行时异常。 */
    void ping();
}
