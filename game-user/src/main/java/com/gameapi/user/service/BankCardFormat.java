package com.gameapi.user.service;

import com.gameapi.user.constant.BankCardLimits;

/** 银行卡字段字符集与 ABA 校验。 */
public final class BankCardFormat {

    private BankCardFormat() {
        // 禁止实例化。
    }

    /**
     * 判断持卡人字符是否全部合法。
     *
     * @param value 持卡人
     * @return 全部合法时返回 true
     */
    public static boolean holderCharsValid(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (!holderChar(ch)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 判断字符串是否全是数字。
     *
     * @param value 原文
     * @return 全是数字时返回 true
     */
    public static boolean digitsOnly(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch < '0' || ch > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * 判断是否含控制字符。
     *
     * @param value 原文
     * @return 含控制字符时返回 true
     */
    public static boolean hasControl(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch < BankCardLimits.CONTROL_CHAR_LIMIT || ch == BankCardLimits.DELETE_CHAR) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断 9 位 Routing 是否通过 ABA 校验和。
     *
     * @param routing Routing
     * @return 校验和通过时返回 true
     */
    public static boolean abaValid(String routing) {
        int sum = 0;
        for (int i = 0; i < routing.length(); i++) {
            int digit = routing.charAt(i) - '0';
            sum += digit * abaWeight(i);
        }
        return sum % BankCardLimits.ABA_MODULUS == 0;
    }

    private static boolean holderChar(char ch) {
        return (ch >= 'A' && ch <= 'Z')
                || (ch >= 'a' && ch <= 'z')
                || ch == ' '
                || ch == '.'
                || ch == '\''
                || ch == '-';
    }

    private static int abaWeight(int index) {
        int slot = index % BankCardLimits.ABA_WEIGHT_CYCLE;
        if (slot == 0) {
            return BankCardLimits.ABA_WEIGHT_HIGH;
        }
        if (slot == BankCardLimits.ABA_SLOT_MID) {
            return BankCardLimits.ABA_WEIGHT_MID;
        }
        return 1;
    }
}
