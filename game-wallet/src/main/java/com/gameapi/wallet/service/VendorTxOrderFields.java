package com.gameapi.wallet.service;

import com.gameapi.wallet.model.dto.VendorTxOrderRow;
import java.time.LocalDateTime;

/** 读取注单投影字段，避免聚合逻辑直接穿透 getter 链。 */
final class VendorTxOrderFields {

    private VendorTxOrderFields() {
        // 禁止实例化。
    }

    /**
     * 返回局号。
     *
     * @param order 注单
     * @return 局号
     */
    static String roundIdOf(VendorTxOrderRow order) {
        return order.getVendorRoundId();
    }

    /**
     * 返回状态码。
     *
     * @param order 注单
     * @return 状态码
     */
    static Integer statusOf(VendorTxOrderRow order) {
        return order.getStatus();
    }

    /**
     * 返回游戏 ID。
     *
     * @param order 注单
     * @return 游戏 ID
     */
    static Long gameIdOf(VendorTxOrderRow order) {
        return order.getGameId();
    }

    /**
     * 返回币种。
     *
     * @param order 注单
     * @return 币种
     */
    static String currencyOf(VendorTxOrderRow order) {
        return order.getCurrency();
    }

    /**
     * 返回落库时间。
     *
     * @param order 注单
     * @return 落库时间
     */
    static LocalDateTime createdAtOf(VendorTxOrderRow order) {
        return order.getCreatedAt();
    }

    /**
     * 返回关联流水 ID。
     *
     * @param order 注单
     * @return 流水 ID
     */
    static Long ledgerIdOf(VendorTxOrderRow order) {
        return order.getWalletLedgerId();
    }

    /**
     * 返回动作。
     *
     * @param order 注单
     * @return 动作
     */
    static String actionOf(VendorTxOrderRow order) {
        return order.getAction();
    }

    /**
     * 返回金额最小单位。
     *
     * @param order 注单
     * @return 金额
     */
    static long amountOf(VendorTxOrderRow order) {
        Long amount = order.getAmount();
        return amount == null ? 0L : amount;
    }
}
