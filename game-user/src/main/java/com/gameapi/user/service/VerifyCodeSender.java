package com.gameapi.user.service;

import com.gameapi.user.enums.VerifyCodeChannel;

/** 可替换的验证码发送端口。不绑定具体短信或邮件供应商。 */
public interface VerifyCodeSender {

    /**
     * 向目标投递验证码。失败时抛出异常，调用方不得计频控。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @param code 验证码明文，仅用于投递，禁止写日志
     */
    void send(VerifyCodeChannel channel, String targetKey, String code);
}
