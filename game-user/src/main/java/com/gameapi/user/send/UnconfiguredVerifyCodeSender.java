package com.gameapi.user.send;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.service.VerifyCodeSender;

/** 未配置供应商时的发送端口。失败关闭，不投递、不记录验证码。 */
public final class UnconfiguredVerifyCodeSender implements VerifyCodeSender {

    @Override
    public void send(VerifyCodeChannel channel, String targetKey, String code) {
        throw new IllegalStateException("verification code sender is not configured");
    }
}
