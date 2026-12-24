package com.gameapi.user.service;

import com.gameapi.user.model.dto.PasswordPolicyDTO;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** C 端邮箱密码规则。长度与字母数字要求读取已发布配置。 */
public final class EmailPasswordPolicy {

    private EmailPasswordPolicy() {
        // 禁止实例化。
    }

    /**
     * 校验确认密码与已发布规则。失败时不产生写库副作用。
     *
     * @param newPassword 新密码
     * @param confirmPassword 确认密码
     * @param policy 已发布规则
     */
    public static void requireValid(String newPassword, String confirmPassword, PasswordPolicyDTO policy) {
        requirePolicy(policy);
        if (!sameSecret(newPassword, confirmPassword)) {
            throw PasswordSetFaults.confirmMismatch();
        }
        if (!meetsRules(newPassword, policy)) {
            throw PasswordSetFaults.ruleInvalid();
        }
    }

    private static void requirePolicy(PasswordPolicyDTO policy) {
        if (policy == null || policy.getPasswordMinLength() <= 0 || policy.getPasswordMaxLength() <= 0) {
            throw PasswordSetFaults.ruleInvalid();
        }
    }

    private static boolean meetsRules(String password, PasswordPolicyDTO policy) {
        if (password == null) {
            return false;
        }
        int length = password.length();
        if (length < policy.getPasswordMinLength() || length > policy.getPasswordMaxLength()) {
            return false;
        }
        return !policy.isPasswordRequireLetterAndDigit() || (containsLetter(password) && containsDigit(password));
    }

    private static boolean sameSecret(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        byte[] leftBytes = left.getBytes(StandardCharsets.UTF_8);
        byte[] rightBytes = right.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(leftBytes, rightBytes);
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
