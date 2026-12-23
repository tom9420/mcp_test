package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.VerifyCodeMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.VerifyCodeLimitSnapshotDTO;
import java.net.HttpURLConnection;

/** 按已发布开关拒绝关闭的注册或登录发码。 */
public final class VerifyCodeSwitchPolicy {

    private VerifyCodeSwitchPolicy() {
        // 禁止实例化。
    }

    /**
     * 对应注册或登录开关关闭时拒绝。
     *
     * @param scene 场景
     * @param snapshot 已发布快照
     */
    public static void requireMethodEnabled(VerifyCodeScene scene, VerifyCodeLimitSnapshotDTO snapshot) {
        if (scene.registerSwitch() && !registerEnabled(scene, snapshot)) {
            throw disabled();
        }
        if (scene.loginSwitch() && !loginEnabled(scene, snapshot)) {
            throw disabled();
        }
    }

    private static boolean registerEnabled(VerifyCodeScene scene, VerifyCodeLimitSnapshotDTO snapshot) {
        return scene.channel() == VerifyCodeChannel.SMS ? snapshot.isPhoneRegister() : snapshot.isEmailRegister();
    }

    private static boolean loginEnabled(VerifyCodeScene scene, VerifyCodeLimitSnapshotDTO snapshot) {
        return scene.channel() == VerifyCodeChannel.SMS ? snapshot.isPhoneLogin() : snapshot.isEmailCodeLogin();
    }

    private static ApiException disabled() {
        return new ApiException(
                ApiCodes.CODE_METHOD_DISABLED,
                VerifyCodeMessages.CODE_METHOD_DISABLED.text(),
                HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
