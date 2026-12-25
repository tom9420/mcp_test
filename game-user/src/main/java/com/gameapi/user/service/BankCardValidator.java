package com.gameapi.user.service;

import com.gameapi.common.enums.BankCardMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.constant.BankCardLimits;

/** 银行卡入参规范化与规则校验。失败消息不含字段值。 */
public final class BankCardValidator {

    private BankCardValidator() {
        // 禁止实例化。
    }

    /**
     * 规范化并校验持卡人。
     *
     * @param holder 原始持卡人
     * @return 规范化结果
     */
    public static String requireHolder(String holder) {
        String trimmed = requireText(holder, BankCardMessages.HOLDER_INVALID);
        if (trimmed.length() < BankCardLimits.HOLDER_MIN_LENGTH
                || trimmed.length() > BankCardLimits.HOLDER_MAX_LENGTH
                || !BankCardFormat.holderCharsValid(trimmed)) {
            throw BankCardFaults.badRequest(BankCardMessages.HOLDER_INVALID);
        }
        return trimmed;
    }

    /**
     * 规范化并校验银行名。
     *
     * @param bankName 原始银行名
     * @return 规范化结果
     */
    public static String requireBankName(String bankName) {
        String trimmed = requireText(bankName, BankCardMessages.BANK_NAME_INVALID);
        if (trimmed.length() < BankCardLimits.BANK_NAME_MIN_LENGTH
                || trimmed.length() > BankCardLimits.BANK_NAME_MAX_LENGTH
                || BankCardFormat.hasControl(trimmed)) {
            throw BankCardFaults.badRequest(BankCardMessages.BANK_NAME_INVALID);
        }
        return trimmed;
    }

    /**
     * 校验 9 位 Routing 与 ABA 校验和。
     *
     * @param routingNumber 原始 Routing
     * @return 规范化结果
     */
    public static String requireRouting(String routingNumber) {
        String trimmed = requireText(routingNumber, BankCardMessages.ROUTING_INVALID);
        if (!BankCardLimits.routingLengthOk(trimmed)
                || !BankCardFormat.digitsOnly(trimmed)
                || !BankCardFormat.abaValid(trimmed)) {
            throw BankCardFaults.badRequest(BankCardMessages.ROUTING_INVALID);
        }
        return trimmed;
    }

    /**
     * 校验账号位数。
     *
     * @param accountNumber 原始账号
     * @return 规范化结果
     */
    public static String requireAccount(String accountNumber) {
        String trimmed = requireText(accountNumber, BankCardMessages.ACCOUNT_INVALID);
        if (trimmed.length() < BankCardLimits.ACCOUNT_MIN_LENGTH
                || trimmed.length() > BankCardLimits.ACCOUNT_MAX_LENGTH
                || !BankCardFormat.digitsOnly(trimmed)) {
            throw BankCardFaults.badRequest(BankCardMessages.ACCOUNT_INVALID);
        }
        return trimmed;
    }

    /**
     * 规范化并校验更换原因。
     *
     * @param reason 原始原因
     * @return 规范化结果
     */
    public static String requireReason(String reason) {
        String trimmed = requireText(reason, BankCardMessages.REASON_INVALID);
        if (trimmed.length() < BankCardLimits.REASON_MIN_LENGTH
                || trimmed.length() > BankCardLimits.REASON_MAX_LENGTH
                || BankCardFormat.hasControl(trimmed)) {
            throw BankCardFaults.badRequest(BankCardMessages.REASON_INVALID);
        }
        return trimmed;
    }

    /**
     * 解析银行卡 ID。
     *
     * @param bankCardId 原始 ID
     * @return 数值 ID
     */
    public static long requireCardId(String bankCardId) {
        String trimmed = requireText(bankCardId, BankCardMessages.CARD_ID_INVALID);
        if (trimmed.length() > BankCardLimits.CARD_ID_MAX_LENGTH || !BankCardFormat.digitsOnly(trimmed)) {
            throw BankCardFaults.badRequest(BankCardMessages.CARD_ID_INVALID);
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException ex) {
            ApiException mapped = BankCardFaults.badRequest(BankCardMessages.CARD_ID_INVALID);
            mapped.initCause(ex);
            throw mapped;
        }
    }

    private static String requireText(String value, BankCardMessages message) {
        if (value == null) {
            throw BankCardFaults.badRequest(message);
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw BankCardFaults.badRequest(message);
        }
        return trimmed;
    }
}
