package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletApiMessages;
import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.common.exception.ApiException;
import com.gameapi.wallet.constant.WalletFundsLimits;
import com.gameapi.wallet.enums.WalletBizType;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.model.dto.WalletAdminFundsCommand;
import com.gameapi.wallet.model.dto.WalletCreditDTO;
import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.dto.WalletFundsResult;
import com.gameapi.wallet.model.dto.WalletHoldDTO;
import com.gameapi.wallet.model.dto.WalletReleaseDTO;
import java.net.HttpURLConnection;

/** 把人工调账命令落到已有资金存储，禁止直接改余额。 */
final class WalletAdminFundsApplier {

    private final WalletFundsStore walletFundsStore;

    /**
     * 构造人工资金执行器。
     *
     * @param walletFundsStore 资金存储
     */
    WalletAdminFundsApplier(WalletFundsStore walletFundsStore) {
        this.walletFundsStore = walletFundsStore;
    }

    /**
     * 人工加款或扣款。
     *
     * @param command 调账命令
     * @param direction 资金方向
     * @return 资金结果
     */
    WalletCreditDTO applyManual(WalletAdminFundsCommand command, WalletLedgerDirection direction) {
        if (command.currencyMissing()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.INVALID_CURRENCY.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        requireAdminKeys(command);
        WalletFundsResult result = walletFundsStore.apply(WalletFundsCommand.builder()
                .userId(command.getUserId())
                .currency(command.getCurrency())
                .amountMinor(WalletAmountParser.toMinorUnits(command.getCurrency(), command.getAmount()))
                .idemKey(command.getIdempotencyKey())
                .bizId(command.getAdjustId())
                .bizType(WalletBizType.MANUAL_ADJUST)
                .direction(direction)
                .reason(command.getReason())
                .build());
        String balance = command.gcCurrency()
                ? WalletAmountFormat.gc(result.getAvailableAfter())
                : WalletAmountFormat.sc(result.getAvailableAfter());
        return WalletCreditDTO.builder()
                .ledgerId(result.getLedgerId())
                .balanceAfter(balance)
                .build();
    }

    /**
     * 人工冻结 SC。
     *
     * @param command 调账命令
     * @return 冻结结果
     */
    WalletHoldDTO adminHold(WalletAdminFundsCommand command) {
        requireSc(command);
        requireAdminKeys(command);
        WalletFundsResult result = walletFundsStore.apply(WalletFundsCommand.builder()
                .userId(command.getUserId())
                .currency(WalletCurrency.SC)
                .amountMinor(WalletAmountParser.toMinorUnits(WalletCurrency.SC, command.getAmount()))
                .idemKey(command.getIdempotencyKey())
                .bizId(command.getAdjustId())
                .bizType(WalletBizType.ADMIN_HOLD)
                .direction(WalletLedgerDirection.HOLD)
                .reason(command.getReason())
                .build());
        return WalletHoldDTO.builder()
                .holdId(result.getHoldId())
                .lockedScBalance(WalletAmountFormat.sc(result.getLockedScAfter()))
                .build();
    }

    /**
     * 人工解冻指定 ADMIN_HOLD。
     *
     * @param command 调账命令
     * @return 释放结果
     */
    WalletReleaseDTO adminRelease(WalletAdminFundsCommand command) {
        requireSc(command);
        requireAdminKeys(command);
        if (command.getHoldId() == null) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        WalletFundsResult result = walletFundsStore.apply(WalletFundsCommand.builder()
                .userId(command.getUserId())
                .currency(WalletCurrency.SC)
                .amountMinor(WalletAmountParser.toMinorUnits(WalletCurrency.SC, command.getAmount()))
                .idemKey(command.getIdempotencyKey())
                .bizId(command.getIdempotencyKey())
                .bizType(WalletBizType.ADMIN_RELEASE)
                .direction(WalletLedgerDirection.RELEASE)
                .holdId(command.getHoldId())
                .reason(command.getReason())
                .build());
        return WalletReleaseDTO.builder()
                .scBalance(WalletAmountFormat.sc(result.getAvailableAfter()))
                .lockedScBalance(WalletAmountFormat.sc(result.getLockedScAfter()))
                .build();
    }

    private static void requireAdminKeys(WalletAdminFundsCommand command) {
        WalletFundsSupport.requireKey(
                command.getAdjustId(), WalletFundsLimits.BIZ_ID_MAX, ApiMessages.BAD_REQUEST.text());
        WalletFundsSupport.requireKey(
                command.getIdempotencyKey(),
                WalletFundsLimits.IDEM_KEY_MAX,
                ApiMessages.IDEMPOTENCY_KEY_REQUIRED.text());
        if (command.getReason() == null || command.getReason().isBlank()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.REASON_REQUIRED.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        WalletFundsSupport.requireKey(
                command.getReason(), WalletFundsLimits.REASON_MAX, ApiMessages.REASON_REQUIRED.text());
    }

    private static void requireSc(WalletAdminFundsCommand command) {
        if (!command.scCurrency()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    WalletApiMessages.ADMIN_HOLD_SC_ONLY.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
    }
}
