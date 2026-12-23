package com.gameapi.admin.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 后台密码规则：8 到 32 位，且同时包含字母和数字。 */
public final class AdminPasswordPolicy {

    private static final int MIN_LENGTH = 8;

    private static final int MAX_LENGTH = 32;

    private AdminPasswordPolicy() {
        // 禁止实例化。
    }

    /**
     * 校验明文密码。
     *
     * @param password 明文密码
     */
    public static void requireValid(String password) {
        if (password == null
                || password.length() < MIN_LENGTH
                || password.length() > MAX_LENGTH
                || !containsLetter(password)
                || !containsDigit(password)) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    ApiMessages.ADMIN_PASSWORD_INVALID.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
    }

    private static boolean containsLetter(String password) {
        for (int i = 0; i < password.length(); i++) {
            if (Character.isLetter(password.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsDigit(String password) {
        for (int i = 0; i < password.length(); i++) {
            if (Character.isDigit(password.charAt(i))) {
                return true;
            }
        }
        return false;
    }
}
