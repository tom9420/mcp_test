package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.wallet.constant.WalletFundsLimits;
import com.gameapi.wallet.enums.WalletBizType;
import com.gameapi.wallet.enums.WalletIdempotentStatus;
import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.dto.WalletFundsResult;
import com.gameapi.wallet.model.entity.WalletIdempotentEntity;
import java.net.HttpURLConnection;
import java.util.Objects;
import org.springframework.dao.DuplicateKeyException;

/** 资金幂等比较、冲突识别与结果还原。 */
public final class WalletFundsSupport {

    private WalletFundsSupport() {
        // 禁止实例化。
    }

    /**
     * 校验业务键非空且不超过上限。
     *
     * @param value 业务键
     * @param maxLen 最大长度
     * @param message 失败文案
     */
    public static void requireKey(String value, int maxLen, String message) {
        if (!WalletFundsLimits.withinLimit(value, maxLen)) {
            throw new ApiException(ApiCodes.BAD_REQUEST, message, HttpURLConnection.HTTP_BAD_REQUEST);
        }
    }

    /**
     * 判断重试请求是否与首次成功请求一致。
     *
     * @param existing 首次幂等单
     * @param command 本次命令
     * @return 一致时返回 true
     */
    public static boolean sameRequest(WalletIdempotentEntity existing, WalletFundsCommand command) {
        return existing.getUserId() != null
                && existing.getUserId() == command.getUserId()
                && command.currencyCode().equals(existing.getCurrency())
                && existing.getAmount() != null
                && existing.getAmount() == command.getAmountMinor()
                && existing.getDirection() != null
                && existing.getDirection() == command.directionCode()
                && command.bizTypeName().equals(existing.getBizType())
                && sameHoldIdentity(existing, command);
    }

    /**
     * 用首次成功记录还原结果。
     *
     * @param existing 首次幂等单
     * @param lockedScAfter 首次成功后的 Locked SC
     * @return 首次结果
     */
    public static WalletFundsResult replay(WalletIdempotentEntity existing, long lockedScAfter) {
        long available =
                existing.getAvailableAfter() == null ? WalletFundsLimits.ZERO_AMOUNT : existing.getAvailableAfter();
        return WalletFundsResult.builder()
                .ledgerId(existing.getLedgerId())
                .availableAfter(available)
                .lockedScAfter(lockedScAfter)
                .holdId(existing.getId())
                .build();
    }

    /**
     * 判断幂等单是否成功。
     *
     * @param existing 幂等单
     * @return 成功时返回 true
     */
    public static boolean success(WalletIdempotentEntity existing) {
        return existing.getStatus() != null && existing.getStatus() == WalletIdempotentStatus.SUCCESS.code();
    }

    /**
     * 判断异常链是否为唯一键冲突。
     *
     * @param error 原始异常
     * @return 重复键时返回 true
     */
    public static boolean duplicate(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof DuplicateKeyException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * 生成 hold 幂等键。
     *
     * @param redeemOrderId Redeem 订单号
     * @return 幂等键
     */
    public static String holdIdemKey(String redeemOrderId) {
        requireKey(redeemOrderId, WalletFundsLimits.BIZ_ID_MAX, ApiMessages.BAD_REQUEST.text());
        return redeemOrderId + WalletFundsLimits.HOLD_IDEM_SUFFIX;
    }

    private static boolean sameHoldIdentity(WalletIdempotentEntity existing, WalletFundsCommand command) {
        if (command.releaseAction()) {
            return command.getHoldId() != null
                    && Long.toString(command.getHoldId()).equals(existing.getResultCode());
        }
        if (WalletBizType.REDEEM_RELEASE.name().equals(existing.getBizType())
                || WalletBizType.ADMIN_RELEASE.name().equals(existing.getBizType())) {
            return false;
        }
        return command.getHoldId() == null && Objects.equals(existing.getBizId(), command.getBizId());
    }
}
