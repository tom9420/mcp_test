package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.common.exception.ApiException;
import com.gameapi.wallet.model.dto.WalletAvailableBalanceDTO;
import com.gameapi.wallet.model.dto.WalletSnapshot;
import com.gameapi.wallet.model.dto.WalletSummaryDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/** 开通零余额钱包、返回摘要，并在不兑换的前提下切换展示币种。 */
@RequiredArgsConstructor
public class WalletService {

    private static final int SC_SCALE = 2;

    private final WalletStore walletStore;
    private final KycHardCheck kycHardCheck;

    /**
     * 内部开通钱包。
     *
     * @param userId 用户 ID
     * @return 钱包摘要
     */
    public WalletSummaryDTO openInternal(long userId) {
        return toSummary(walletStore.openIfAbsent(userId));
    }

    /**
     * 读取钱包摘要。失败时不得返回零余额。
     *
     * @param userId 用户 ID
     * @return 钱包摘要
     */
    public WalletSummaryDTO summary(long userId) {
        try {
            return toSummary(walletStore.load(userId));
        } catch (IllegalStateException ex) {
            throw summaryFailed(ex);
        }
    }

    /**
     * 读取钱包快照。账户不存在时返回空，其它失败整单失败。
     *
     * @param userId 用户 ID
     * @return 快照
     */
    public Optional<WalletSnapshot> findSnapshot(long userId) {
        try {
            return Optional.of(walletStore.load(userId));
        } catch (IllegalStateException ex) {
            if (ApiMessages.WALLET_ACCOUNT_NOT_FOUND.text().equals(ex.getMessage())) {
                return Optional.empty();
            }
            throw summaryFailed(ex);
        }
    }

    /**
     * 读取可用 GC/SC。失败时不得返回零余额，也不返回锁定 SC。
     *
     * @param userId 用户 ID
     * @return 可用余额
     */
    public WalletAvailableBalanceDTO availableBalances(long userId) {
        try {
            WalletSnapshot snapshot = walletStore.load(userId);
            return WalletAvailableBalanceDTO.builder()
                    .gcBalance(formatGc(snapshot.getGcAvailable()))
                    .scBalance(formatSc(snapshot.getScAvailable()))
                    .build();
        } catch (IllegalStateException ex) {
            throw summaryFailed(ex);
        }
    }

    /**
     * 切换展示币种，余额不得被兑换。
     *
     * @param userId 用户 ID
     * @param currency 目标币种
     * @return 切换后的摘要
     */
    public WalletSummaryDTO switchCurrency(long userId, WalletCurrency currency) {
        if (currency == null) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.INVALID_CURRENCY.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        WalletSnapshot before = walletStore.load(userId);
        WalletSnapshot after = walletStore.switchCurrency(userId, currency);
        if (balancesChanged(before, after)) {
            throw new ApiException(
                    ApiCodes.INTERNAL_ERROR,
                    ApiMessages.CURRENCY_SWITCH_NO_CONVERT.text(),
                    HttpURLConnection.HTTP_INTERNAL_ERROR);
        }
        return toSummary(after);
    }

    private WalletSummaryDTO toSummary(WalletSnapshot snapshot) {
        return WalletSummaryDTO.builder()
                .gcBalance(formatGc(snapshot.getGcAvailable()))
                .scBalance(formatSc(snapshot.getScAvailable()))
                .lockedScBalance(formatSc(snapshot.getLockedSc()))
                .currentCurrency(snapshot.getCurrentCurrency())
                .kycStatus(kycHardCheck.statusForDisplay())
                .build();
    }

    private static boolean balancesChanged(WalletSnapshot before, WalletSnapshot after) {
        return before.getGcAvailable() != after.getGcAvailable()
                || before.getScAvailable() != after.getScAvailable()
                || before.getLockedSc() != after.getLockedSc();
    }

    private static ApiException summaryFailed(IllegalStateException cause) {
        ApiException failed = new ApiException(
                ApiCodes.WALLET_SUMMARY_FAILED,
                ApiMessages.WALLET_SUMMARY_FAILED.text(),
                HttpURLConnection.HTTP_INTERNAL_ERROR);
        failed.initCause(cause);
        return failed;
    }

    /**
     * 将 GC 最小单位格式化为整数字符串。
     *
     * @param amount GC 数量
     * @return 展示字符串
     */
    static String formatGc(long amount) {
        return Long.toString(amount);
    }

    /**
     * 将 SC 最小单位格式化为两位小数字符串。
     *
     * @param minorUnits SC 最小单位
     * @return 展示字符串
     */
    static String formatSc(long minorUnits) {
        return BigDecimal.valueOf(minorUnits, SC_SCALE)
                .setScale(SC_SCALE, RoundingMode.UNNECESSARY)
                .toPlainString();
    }
}
