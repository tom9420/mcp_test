package com.gameapi.user.service;

import com.gameapi.user.constant.BankCardLimits;

/** 银行卡展示脱敏。 */
public final class BankCardMasker {

    private static final String ACCOUNT_MASK = "****";

    private static final String ROUTING_MASK = "*****";

    private BankCardMasker() {
        // 禁止实例化。
    }

    /**
     * 脱敏账号，仅保留末四位。
     *
     * @param accountNumber 账号
     * @return 脱敏结果
     */
    public static String account(String accountNumber) {
        return maskKeepLast(accountNumber, ACCOUNT_MASK);
    }

    /**
     * 由已存末四位还原账号脱敏展示。
     *
     * @param last4 末四位
     * @return 脱敏结果
     */
    public static String accountFromLast4(String last4) {
        return ACCOUNT_MASK + last4;
    }

    /**
     * 脱敏 Routing，仅保留末四位。
     *
     * @param routingNumber Routing
     * @return 脱敏结果
     */
    public static String routing(String routingNumber) {
        return ROUTING_MASK + routingNumber.substring(routingNumber.length() - BankCardLimits.LAST4_LENGTH);
    }

    /**
     * 由已存末四位还原 Routing 脱敏展示。
     *
     * @param last4 末四位
     * @return 脱敏结果
     */
    public static String routingFromLast4(String last4) {
        return ROUTING_MASK + last4;
    }

    /**
     * 脱敏持卡人，仅保留首字符。
     *
     * @param holder 持卡人
     * @return 脱敏结果
     */
    public static String holder(String holder) {
        if (holder.length() == BankCardLimits.HOLDER_SINGLE_LENGTH) {
            return "*";
        }
        return holder.charAt(0) + "*".repeat(holder.length() - 1);
    }

    /**
     * 截取末四位。
     *
     * @param value 原文
     * @return 末四位
     */
    public static String last4(String value) {
        return value.substring(value.length() - BankCardLimits.LAST4_LENGTH);
    }

    private static String maskKeepLast(String value, String mask) {
        if (value.length() <= BankCardLimits.LAST4_LENGTH) {
            return mask;
        }
        return mask + last4(value);
    }
}
