package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.VerifyCodeMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.constant.VerifyCodeLimits;
import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.enums.VerifyCodeScene;
import java.net.HttpURLConnection;
import java.util.Locale;
import java.util.regex.Pattern;

/** 规范化场景与目标。 */
public final class VerifyCodeNormalizer {

    private static final Pattern DIGIT_PATTERN = Pattern.compile("^[0-9]+$");

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private VerifyCodeNormalizer() {
        // 禁止实例化。
    }

    /**
     * 解析场景。
     *
     * @param raw 原始场景
     * @return 场景
     */
    public static VerifyCodeScene requireScene(String raw) {
        VerifyCodeScene scene = VerifyCodeScene.fromRaw(raw);
        if (scene == null) {
            throw bad(VerifyCodeMessages.CODE_SCENE_INVALID);
        }
        return scene;
    }

    /**
     * 规范化目标。短信拼接国家码，邮箱转小写。
     *
     * @param scene 场景
     * @param target 原始目标
     * @param countryCode 国家码
     * @return 规范化目标
     */
    public static String requireTarget(VerifyCodeScene scene, String target, String countryCode) {
        if (scene.channel() == VerifyCodeChannel.SMS) {
            return smsTarget(target, countryCode);
        }
        return emailTarget(target);
    }

    private static String smsTarget(String target, String countryCode) {
        String country = digits(countryCode, VerifyCodeMessages.CODE_COUNTRY_REQUIRED);
        if (!VerifyCodeLimits.countryLengthOk(country.length())) {
            throw bad(VerifyCodeMessages.CODE_COUNTRY_REQUIRED);
        }
        String phone = digits(target, VerifyCodeMessages.CODE_TARGET_INVALID);
        if (!VerifyCodeLimits.phoneLengthOk(phone.length())) {
            throw bad(VerifyCodeMessages.CODE_TARGET_INVALID);
        }
        return country + ":" + phone;
    }

    private static String emailTarget(String target) {
        if (target == null || target.isBlank()) {
            throw bad(VerifyCodeMessages.CODE_TARGET_INVALID);
        }
        String email = target.trim().toLowerCase(Locale.ROOT);
        if (email.length() > VerifyCodeLimits.EMAIL_MAX_LENGTH
                || !EMAIL.matcher(email).matches()) {
            throw bad(VerifyCodeMessages.CODE_TARGET_INVALID);
        }
        return email;
    }

    private static String digits(String raw, VerifyCodeMessages message) {
        if (raw == null || raw.isBlank()) {
            throw bad(message);
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("+")) {
            trimmed = trimmed.substring(1);
        }
        if (!DIGIT_PATTERN.matcher(trimmed).matches()) {
            throw bad(message);
        }
        return trimmed;
    }

    private static ApiException bad(VerifyCodeMessages message) {
        return new ApiException(ApiCodes.BAD_REQUEST, message.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
