package com.gameapi.admin.enums;

import com.gameapi.admin.model.dto.AuthConfigRecord;
import com.gameapi.admin.model.dto.AuthConfigSnapshotDTO;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 登录注册配置值解析与快照组装。 */
public final class AuthConfigValues {

    private static final String TRUE_TEXT = "true";

    private AuthConfigValues() {
        // 禁止实例化。
    }

    /**
     * 校验并规范化待发布值。
     *
     * @param key 配置键
     * @param rawValue 原始值
     * @return 规范化后的值
     */
    public static String normalize(AuthConfigKey key, String rawValue) {
        return key.normalized(rawValue);
    }

    /**
     * 组装当前已发布快照，并按平台裁剪 Apple 入口。
     *
     * @param rows 配置行
     * @param platform 客户端平台
     * @return 快照
     */
    public static AuthConfigSnapshotDTO snapshot(List<AuthConfigRecord> rows, String platform) {
        Map<String, String> values = index(rows);
        boolean appleStored = TRUE_TEXT.equals(textOf(values, AuthConfigKey.APPLE_LOGIN));
        String normalizedPlatform = platform == null ? "" : platform.trim().toLowerCase(Locale.ROOT);
        boolean appleVisible = appleStored && ClientHeaders.PLATFORM_IOS.equals(normalizedPlatform);
        return AuthConfigSnapshotDTO.builder()
                .configVersion(Integer.parseInt(textOf(values, AuthConfigKey.CONFIG_VERSION)))
                .agreementVersion(textOf(values, AuthConfigKey.AGREEMENT_VERSION))
                .phoneRegister(TRUE_TEXT.equals(textOf(values, AuthConfigKey.PHONE_REGISTER)))
                .phoneLogin(TRUE_TEXT.equals(textOf(values, AuthConfigKey.PHONE_LOGIN)))
                .emailRegister(TRUE_TEXT.equals(textOf(values, AuthConfigKey.EMAIL_REGISTER)))
                .emailCodeLogin(TRUE_TEXT.equals(textOf(values, AuthConfigKey.EMAIL_CODE_LOGIN)))
                .emailPasswordLogin(TRUE_TEXT.equals(textOf(values, AuthConfigKey.EMAIL_PASSWORD_LOGIN)))
                .googleLogin(TRUE_TEXT.equals(textOf(values, AuthConfigKey.GOOGLE_LOGIN)))
                .facebookLogin(TRUE_TEXT.equals(textOf(values, AuthConfigKey.FACEBOOK_LOGIN)))
                .xLogin(TRUE_TEXT.equals(textOf(values, AuthConfigKey.X_LOGIN)))
                .tiktokLogin(TRUE_TEXT.equals(textOf(values, AuthConfigKey.TIKTOK_LOGIN)))
                .appleLogin(appleVisible)
                .smsAccountHourly(Integer.parseInt(textOf(values, AuthConfigKey.SMS_ACCOUNT_HOURLY)))
                .smsAccountDaily(Integer.parseInt(textOf(values, AuthConfigKey.SMS_ACCOUNT_DAILY)))
                .smsIpHourly(Integer.parseInt(textOf(values, AuthConfigKey.SMS_IP_HOURLY)))
                .smsDeviceHourly(Integer.parseInt(textOf(values, AuthConfigKey.SMS_DEVICE_HOURLY)))
                .smsCooldownSeconds(Integer.parseInt(textOf(values, AuthConfigKey.SMS_COOLDOWN_SECONDS)))
                .smsTtlSeconds(Integer.parseInt(textOf(values, AuthConfigKey.SMS_TTL_SECONDS)))
                .smsDailyFullNoAutoIncrease(TRUE_TEXT.equals(textOf(values, AuthConfigKey.SMS_DAILY_FULL_NO_AUTO)))
                .emailAccountHourly(Integer.parseInt(textOf(values, AuthConfigKey.EMAIL_ACCOUNT_HOURLY)))
                .emailAccountDaily(Integer.parseInt(textOf(values, AuthConfigKey.EMAIL_ACCOUNT_DAILY)))
                .emailIpHourly(Integer.parseInt(textOf(values, AuthConfigKey.EMAIL_IP_HOURLY)))
                .emailDeviceHourly(Integer.parseInt(textOf(values, AuthConfigKey.EMAIL_DEVICE_HOURLY)))
                .emailCooldownSeconds(Integer.parseInt(textOf(values, AuthConfigKey.EMAIL_COOLDOWN_SECONDS)))
                .emailTtlSeconds(Integer.parseInt(textOf(values, AuthConfigKey.EMAIL_TTL_SECONDS)))
                .emailDailyFullNoAutoIncrease(TRUE_TEXT.equals(textOf(values, AuthConfigKey.EMAIL_DAILY_FULL_NO_AUTO)))
                .phoneRegisterNoPassword(TRUE_TEXT.equals(textOf(values, AuthConfigKey.PHONE_REGISTER_NO_PASSWORD)))
                .emailRegisterPasswordOptional(
                        TRUE_TEXT.equals(textOf(values, AuthConfigKey.EMAIL_REGISTER_PASSWORD_OPTIONAL)))
                .phoneLoginNoAutoRegister(TRUE_TEXT.equals(textOf(values, AuthConfigKey.PHONE_LOGIN_NO_AUTO_REGISTER)))
                .passwordMinLength(Integer.parseInt(textOf(values, AuthConfigKey.PASSWORD_MIN_LENGTH)))
                .passwordMaxLength(Integer.parseInt(textOf(values, AuthConfigKey.PASSWORD_MAX_LENGTH)))
                .passwordRequireLetterAndDigit(
                        TRUE_TEXT.equals(textOf(values, AuthConfigKey.PASSWORD_REQUIRE_LETTER_DIGIT)))
                .passwordFailLockCount(Integer.parseInt(textOf(values, AuthConfigKey.PASSWORD_FAIL_LOCK_COUNT)))
                .passwordFailLockMinutes(Integer.parseInt(textOf(values, AuthConfigKey.PASSWORD_FAIL_LOCK_MINUTES)))
                .passwordDailyUnlockCycles(Integer.parseInt(textOf(values, AuthConfigKey.PASSWORD_DAILY_UNLOCK_CYCLES)))
                .passwordLockDoesNotAffectCodeLogin(
                        TRUE_TEXT.equals(textOf(values, AuthConfigKey.PASSWORD_LOCK_KEEP_CODE_LOGIN)))
                .codeFailInvalidateCount(Integer.parseInt(textOf(values, AuthConfigKey.CODE_FAIL_INVALIDATE_COUNT)))
                .registerMustAcceptAgreement(
                        TRUE_TEXT.equals(textOf(values, AuthConfigKey.REGISTER_MUST_ACCEPT_AGREEMENT)))
                .build();
    }

    /**
     * 关闭开关时至少保留一种登录方式和一种注册方式。
     *
     * @param key 配置键
     * @param nextValue 新值
     * @param current 当前值
     */
    public static void requireRemainingMethods(AuthConfigKey key, String nextValue, Map<String, String> current) {
        if (key.valueType() != AuthConfigValueType.BOOL || TRUE_TEXT.equals(nextValue)) {
            return;
        }
        Map<String, String> preview = new HashMap<>(current);
        preview.put(key.key(), nextValue);
        if (key.loginSwitch() && !hasEnabled(preview, true)) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    ApiMessages.AUTH_CONFIG_LAST_LOGIN.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
        if (key.registerSwitch() && !hasEnabled(preview, false)) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    ApiMessages.AUTH_CONFIG_LAST_REGISTER.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
    }

    /**
     * 按配置键索引当前值。
     *
     * @param rows 配置行
     * @return 键值映射
     */
    public static Map<String, String> index(List<AuthConfigRecord> rows) {
        Map<String, String> values = new HashMap<>();
        for (AuthConfigRecord row : rows) {
            values.put(row.getConfigKey(), row.getConfigValue());
        }
        return values;
    }

    /**
     * 返回目录中的全部配置键。
     *
     * @return 配置键
     */
    public static List<String> catalogKeys() {
        AuthConfigKey[] keys = AuthConfigKey.values();
        ArrayList<String> names = new ArrayList<>();
        for (AuthConfigKey key : keys) {
            names.add(key.key());
        }
        return List.copyOf(names);
    }

    private static boolean hasEnabled(Map<String, String> values, boolean login) {
        for (AuthConfigKey key : AuthConfigKey.values()) {
            boolean matched = login ? key.loginSwitch() && key != AuthConfigKey.APPLE_LOGIN : key.registerSwitch();
            if (matched && TRUE_TEXT.equals(textOf(values, key))) {
                return true;
            }
        }
        return false;
    }

    private static String textOf(Map<String, String> values, AuthConfigKey key) {
        String value = values.get(key.key());
        if (value == null || value.isBlank()) {
            return key.defaultValue();
        }
        return value;
    }
}
