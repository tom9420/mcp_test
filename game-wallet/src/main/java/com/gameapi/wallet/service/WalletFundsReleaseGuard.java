package com.gameapi.wallet.service;

import com.gameapi.wallet.enums.WalletBizType;
import com.gameapi.wallet.enums.WalletIdempotentStatus;
import com.gameapi.wallet.enums.WalletLedgerDirection;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.dto.WalletReleaseSumQuery;
import com.gameapi.wallet.model.entity.WalletIdempotentEntity;

/** 校验 Redeem hold 是否仍可按请求金额释放。 */
public final class WalletFundsReleaseGuard {

    private final WalletPreferenceMapper preferenceMapper;

    /**
     * 构造释放校验。
     *
     * @param preferenceMapper 幂等 Mapper
     */
    public WalletFundsReleaseGuard(WalletPreferenceMapper preferenceMapper) {
        this.preferenceMapper = preferenceMapper;
    }

    /**
     * 释放前校验 hold 存在且剩余锁定足够。
     *
     * @param command 资金命令
     */
    public void assertReleasable(WalletFundsCommand command) {
        if (!command.releaseAction()) {
            return;
        }
        WalletIdempotentEntity hold = preferenceMapper.findIdempotentById(command.getHoldId());
        if (!validHold(hold, command.getUserId())) {
            throw WalletFundsErrors.holdMissing();
        }
        long remain = hold.getAmount() - releasedAmount(command);
        if (command.getAmountMinor() > remain) {
            throw WalletFundsErrors.releaseExceeds();
        }
    }

    private boolean validHold(WalletIdempotentEntity hold, long userId) {
        return hold != null
                && hold.getUserId() != null
                && hold.getUserId() == userId
                && WalletBizType.REDEEM_HOLD.name().equals(hold.getBizType())
                && WalletFundsSupport.success(hold);
    }

    private long releasedAmount(WalletFundsCommand command) {
        Long sum = preferenceMapper.sumReleasedAmount(WalletReleaseSumQuery.builder()
                .userId(command.getUserId())
                .holdId(Long.toString(command.getHoldId()))
                .direction(WalletLedgerDirection.RELEASE.code())
                .status(WalletIdempotentStatus.SUCCESS.code())
                .build());
        return sum == null ? 0L : sum;
    }
}
