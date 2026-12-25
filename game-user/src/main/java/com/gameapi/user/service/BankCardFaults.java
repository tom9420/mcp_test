package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.BankCardApiCodes;
import com.gameapi.common.enums.BankCardMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 银行卡绑定失败映射。 */
public final class BankCardFaults {

    private BankCardFaults() {
        // 禁止实例化。
    }

    /**
     * 字段非法。
     *
     * @param message 字段原因
     * @return 400 异常
     */
    public static ApiException badRequest(BankCardMessages message) {
        return new ApiException(ApiCodes.BAD_REQUEST, message.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }

    /**
     * 已绑定银行卡。
     *
     * @return 409 异常
     */
    public static ApiException alreadyBound() {
        return conflict(BankCardApiCodes.BANK_CARD_ALREADY_BOUND, BankCardMessages.ALREADY_BOUND);
    }

    /**
     * 尚未绑定银行卡。
     *
     * @return 409 异常
     */
    public static ApiException notBound() {
        return conflict(BankCardApiCodes.BANK_CARD_NOT_BOUND, BankCardMessages.NOT_BOUND);
    }

    /**
     * 更换申请审核中。
     *
     * @return 409 异常
     */
    public static ApiException replacePending() {
        return conflict(BankCardApiCodes.BANK_CARD_REPLACE_PENDING, BankCardMessages.REPLACE_PENDING);
    }

    /**
     * 银行卡不存在或不属于当前用户。
     *
     * @return 404 异常
     */
    public static ApiException notFound() {
        return new ApiException(
                BankCardApiCodes.BANK_CARD_NOT_FOUND,
                BankCardMessages.NOT_FOUND.text(),
                HttpURLConnection.HTTP_NOT_FOUND);
    }

    private static ApiException conflict(BankCardApiCodes code, BankCardMessages message) {
        return new ApiException(code, message.text(), HttpURLConnection.HTTP_CONFLICT);
    }
}
