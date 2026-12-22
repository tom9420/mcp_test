package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 资金接口失败时的稳定业务异常。 */
public final class WalletFundsErrors {

    private WalletFundsErrors() {
        // 禁止实例化。
    }

    /**
     * 构造幂等冲突异常。
     *
     * @return 冲突异常
     */
    public static ApiException conflict() {
        return new ApiException(
                ApiCodes.IDEMPOTENCY_CONFLICT,
                ApiMessages.IDEMPOTENCY_CONFLICT.text(),
                HttpURLConnection.HTTP_CONFLICT);
    }

    /**
     * 构造账户不存在异常。
     *
     * @return 账户不存在异常
     */
    public static ApiException notFoundAccount() {
        return new ApiException(
                ApiCodes.WALLET_ACCOUNT_NOT_FOUND,
                ApiMessages.WALLET_ACCOUNT_NOT_FOUND.text(),
                HttpURLConnection.HTTP_NOT_FOUND);
    }

    /**
     * 构造账户状态不可用异常。
     *
     * @return 账户状态异常
     */
    public static ApiException accountStatus() {
        return new ApiException(
                ApiCodes.WALLET_ACCOUNT_STATUS_INVALID,
                ApiMessages.WALLET_ACCOUNT_STATUS_INVALID.text(),
                HttpURLConnection.HTTP_CONFLICT);
    }

    /**
     * 构造余额不足异常。
     *
     * @return 余额不足异常
     */
    public static ApiException insufficient() {
        return new ApiException(
                ApiCodes.INSUFFICIENT_BALANCE,
                ApiMessages.INSUFFICIENT_BALANCE.text(),
                HttpURLConnection.HTTP_CONFLICT);
    }

    /**
     * 构造冻结单不存在异常。
     *
     * @return 冻结单不存在异常
     */
    public static ApiException holdMissing() {
        return new ApiException(
                ApiCodes.HOLD_NOT_FOUND, ApiMessages.HOLD_NOT_FOUND.text(), HttpURLConnection.HTTP_NOT_FOUND);
    }

    /**
     * 构造超额释放异常。
     *
     * @return 超额释放异常
     */
    public static ApiException releaseExceeds() {
        return new ApiException(
                ApiCodes.RELEASE_EXCEEDS_HOLD,
                ApiMessages.RELEASE_EXCEEDS_HOLD.text(),
                HttpURLConnection.HTTP_CONFLICT);
    }

    /**
     * 构造处理中冲突异常。
     *
     * @return 冲突异常
     */
    public static ApiException processing() {
        return new ApiException(ApiCodes.CONFLICT, ApiMessages.CONFLICT.text(), HttpURLConnection.HTTP_CONFLICT);
    }
}
