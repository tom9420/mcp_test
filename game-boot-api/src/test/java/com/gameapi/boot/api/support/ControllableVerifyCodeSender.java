package com.gameapi.boot.api.support;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.service.VerifyCodeSender;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** 测试用可控发送替身。可读取最近一次验证码，不写日志。 */
public final class ControllableVerifyCodeSender implements VerifyCodeSender {

    private final AtomicBoolean failNext = new AtomicBoolean(false);

    private final AtomicReference<String> lastCode = new AtomicReference<>();

    private final AtomicReference<String> lastTarget = new AtomicReference<>();

    /** 下一次发送失败。 */
    public void failNext() {
        failNext.set(true);
    }

    /** 恢复成功发送。 */
    public void succeed() {
        failNext.set(false);
    }

    /**
     * 返回最近一次发出的验证码。
     *
     * @return 验证码
     */
    public String lastCode() {
        return lastCode.get();
    }

    /**
     * 返回最近一次目标。
     *
     * @return 规范化目标
     */
    public String lastTarget() {
        return lastTarget.get();
    }

    /** 清空替身状态。 */
    public void reset() {
        failNext.set(false);
        lastCode.set(null);
        lastTarget.set(null);
    }

    @Override
    public void send(VerifyCodeChannel channel, String targetKey, String code) {
        if (failNext.getAndSet(false)) {
            throw new IllegalStateException("forced send failure");
        }
        lastTarget.set(targetKey);
        lastCode.set(code);
    }
}
