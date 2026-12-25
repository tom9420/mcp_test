package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 确认当前用户钱包账户存在。 */
final class WalletQueryAccount {

    private WalletQueryAccount() {
        // 禁止实例化。
    }

    /**
     * 账户不存在时抛出与摘要相同的失败。
     *
     * @param queryStore 查询存储
     * @param userId 用户 ID
     */
    static void require(WalletQueryStore queryStore, long userId) {
        try {
            queryStore.requireAccount(userId);
        } catch (IllegalStateException ex) {
            ApiException failed = new ApiException(
                    ApiCodes.WALLET_SUMMARY_FAILED,
                    ApiMessages.WALLET_SUMMARY_FAILED.text(),
                    HttpURLConnection.HTTP_INTERNAL_ERROR);
            failed.initCause(ex);
            throw failed;
        }
    }
}
