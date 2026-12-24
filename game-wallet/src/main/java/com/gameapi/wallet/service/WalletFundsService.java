package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.common.exception.ApiException;
import com.gameapi.wallet.constant.WalletFundsLimits;
import com.gameapi.wallet.enums.WalletBizType;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.model.dto.WalletAdminFundsCommand;
import com.gameapi.wallet.model.dto.WalletCreditCommand;
import com.gameapi.wallet.model.dto.WalletCreditDTO;
import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.dto.WalletFundsResult;
import com.gameapi.wallet.model.dto.WalletHoldCommand;
import com.gameapi.wallet.model.dto.WalletHoldDTO;
import com.gameapi.wallet.model.dto.WalletReleaseCommand;
import com.gameapi.wallet.model.dto.WalletReleaseDTO;
import java.net.HttpURLConnection;

/** 内部入账、扣减、Redeem 冻结与释放，以及后台人工调账。 */
public class WalletFundsService {

    private final WalletFundsStore walletFundsStore;
    private final WalletAdminFundsApplier adminFundsApplier;

    /**
     * 构造资金服务。
     *
     * @param walletFundsStore 资金存储
     */
    public WalletFundsService(WalletFundsStore walletFundsStore) {
        this.walletFundsStore = walletFundsStore;
        this.adminFundsApplier = new WalletAdminFundsApplier(walletFundsStore);
    }

    /**
     * 入账。
     *
     * @param command 入账命令
     * @return 入账结果
     */
    public WalletCreditDTO credit(WalletCreditCommand command) {
        return creditOrDebit(command, WalletBizType.CREDIT, WalletLedgerDirection.CREDIT);
    }

    /**
     * 扣减可用余额。
     *
     * @param command 扣减命令
     * @return 扣减结果
     */
    public WalletCreditDTO debit(WalletCreditCommand command) {
        return creditOrDebit(command, WalletBizType.DEBIT, WalletLedgerDirection.DEBIT);
    }

    /**
     * 冻结 SC。
     *
     * @param command 冻结命令
     * @return 冻结结果
     */
    public WalletHoldDTO hold(WalletHoldCommand command) {
        String idemKey = WalletFundsSupport.holdIdemKey(command.getRedeemOrderId());
        WalletFundsResult result = walletFundsStore.apply(WalletFundsCommand.builder()
                .userId(command.getUserId())
                .currency(WalletCurrency.SC)
                .amountMinor(WalletAmountParser.toMinorUnits(WalletCurrency.SC, command.getAmount()))
                .idemKey(idemKey)
                .bizId(command.getRedeemOrderId())
                .bizType(WalletBizType.REDEEM_HOLD)
                .direction(WalletLedgerDirection.HOLD)
                .build());
        return WalletHoldDTO.builder()
                .holdId(result.getHoldId())
                .lockedScBalance(WalletAmountFormat.sc(result.getLockedScAfter()))
                .build();
    }

    /**
     * 释放 Locked SC。
     *
     * @param command 释放命令
     * @return 释放结果
     */
    public WalletReleaseDTO release(WalletReleaseCommand command) {
        if (command.getReason() == null || command.getReason().isBlank()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.REASON_REQUIRED.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        WalletFundsSupport.requireKey(
                command.getIdempotencyKey(),
                WalletFundsLimits.IDEM_KEY_MAX,
                ApiMessages.IDEMPOTENCY_KEY_REQUIRED.text());
        WalletFundsSupport.requireKey(
                command.getReason(), WalletFundsLimits.REASON_MAX, ApiMessages.REASON_REQUIRED.text());
        WalletFundsResult result = walletFundsStore.apply(WalletFundsCommand.builder()
                .userId(command.getUserId())
                .currency(WalletCurrency.SC)
                .amountMinor(WalletAmountParser.toMinorUnits(WalletCurrency.SC, command.getAmount()))
                .idemKey(command.getIdempotencyKey())
                .bizId(command.getIdempotencyKey())
                .bizType(WalletBizType.REDEEM_RELEASE)
                .direction(WalletLedgerDirection.RELEASE)
                .holdId(command.getHoldId())
                .reason(command.getReason())
                .build());
        return WalletReleaseDTO.builder()
                .scBalance(WalletAmountFormat.sc(result.getAvailableAfter()))
                .lockedScBalance(WalletAmountFormat.sc(result.getLockedScAfter()))
                .build();
    }

    /**
     * 人工加款。
     *
     * @param command 调账命令
     * @return 入账结果
     */
    public WalletCreditDTO manualCredit(WalletAdminFundsCommand command) {
        return adminFundsApplier.applyManual(command, WalletLedgerDirection.CREDIT);
    }

    /**
     * 人工扣款。
     *
     * @param command 调账命令
     * @return 扣减结果
     */
    public WalletCreditDTO manualDebit(WalletAdminFundsCommand command) {
        return adminFundsApplier.applyManual(command, WalletLedgerDirection.DEBIT);
    }

    /**
     * 人工冻结 SC。
     *
     * @param command 调账命令
     * @return 冻结结果
     */
    public WalletHoldDTO adminHold(WalletAdminFundsCommand command) {
        return adminFundsApplier.adminHold(command);
    }

    /**
     * 人工解冻指定 ADMIN_HOLD。
     *
     * @param command 调账命令
     * @return 释放结果
     */
    public WalletReleaseDTO adminRelease(WalletAdminFundsCommand command) {
        return adminFundsApplier.adminRelease(command);
    }

    private WalletCreditDTO creditOrDebit(
            WalletCreditCommand command, WalletBizType bizType, WalletLedgerDirection direction) {
        if (command.getCurrency() == null) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.INVALID_CURRENCY.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        WalletFundsSupport.requireKey(
                command.getSourceId(), WalletFundsLimits.BIZ_ID_MAX, ApiMessages.BAD_REQUEST.text());
        WalletFundsSupport.requireKey(
                command.getIdempotencyKey(),
                WalletFundsLimits.IDEM_KEY_MAX,
                ApiMessages.IDEMPOTENCY_KEY_REQUIRED.text());
        WalletFundsResult result = walletFundsStore.apply(WalletFundsCommand.builder()
                .userId(command.getUserId())
                .currency(command.getCurrency())
                .amountMinor(WalletAmountParser.toMinorUnits(command.getCurrency(), command.getAmount()))
                .idemKey(command.getIdempotencyKey())
                .bizId(command.getSourceId())
                .bizType(bizType)
                .direction(direction)
                .build());
        String balance = command.gcCurrency()
                ? WalletAmountFormat.gc(result.getAvailableAfter())
                : WalletAmountFormat.sc(result.getAvailableAfter());
        return WalletCreditDTO.builder()
                .ledgerId(result.getLedgerId())
                .balanceAfter(balance)
                .build();
    }
}
