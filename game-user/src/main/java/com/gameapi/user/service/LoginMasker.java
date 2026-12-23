package com.gameapi.user.service;

import com.gameapi.user.constant.LoginLimits;

/** 登录响应中的手机号与邮箱脱敏。 */
public final class LoginMasker {

    private static final String MASK = "****";

    private LoginMasker() {
        // 禁止实例化。
    }

    /**
     * 脱敏手机号，仅保留末尾若干位。
     *
     * @param phone 规范化手机号
     * @return 脱敏结果，空值返回 null
     */
    public static String phone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String trimmed = phone.trim();
        if (trimmed.length() <= LoginLimits.PHONE_MASK_KEEP) {
            return MASK;
        }
        return MASK + trimmed.substring(trimmed.length() - LoginLimits.PHONE_MASK_KEEP);
    }

    /**
     * 脱敏邮箱，保留本地部分首字符与域名。
     *
     * @param email 小写邮箱
     * @return 脱敏结果，空值返回 null
     */
    public static String email(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String trimmed = email.trim();
        int at = trimmed.indexOf('@');
        if (at <= 0) {
            return MASK;
        }
        String local = trimmed.substring(0, at);
        String domain = trimmed.substring(at);
        if (local.length() <= LoginLimits.EMAIL_MASK_KEEP) {
            return MASK + domain;
        }
        return local.substring(0, LoginLimits.EMAIL_MASK_KEEP) + MASK + domain;
    }
}
