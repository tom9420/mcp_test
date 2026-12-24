package com.gameapi.boot.api.service;

import com.gameapi.admin.constant.WalletAdminLimits;
import com.gameapi.admin.enums.WalletAdjustAction;
import com.gameapi.boot.api.model.dto.AdminWalletAdjustCommand;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;

/** 校验人工调账入参，不改余额。 */
final class AdminWalletAdjustValidator {

    private AdminWalletAdjustValidator() {
        // 禁止实例化。
    }

    /**
     * 解析并校验调账动作。
     *
     * @param command 调账命令
     * @return 动作
     */
    static WalletAdjustAction requireAction(AdminWalletAdjustCommand command) {
        WalletAdjustAction action = WalletAdjustAction.fromRaw(command.getAction());
        if (action == null) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    WalletApiMessages.ADJUST_ACTION_INVALID.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return action;
    }

    /**
     * 校验原因与幂等键。
     *
     * @param command 调账命令
     */
    static void requireReasonAndKey(AdminWalletAdjustCommand command) {
        requireReason(command);
        requireIdemKey(command);
    }

    /**
     * 解冻必须带 hold，冻结与解冻只接受 SC。
     *
     * @param action 动作
     * @param command 调账命令
     */
    static void requireHoldRules(WalletAdjustAction action, AdminWalletAdjustCommand command) {
        if (action == WalletAdjustAction.RELEASE && command.getHoldId() == null) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        boolean holdLike = action == WalletAdjustAction.HOLD || action == WalletAdjustAction.RELEASE;
        if (holdLike && !command.scCurrency()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    WalletApiMessages.ADMIN_HOLD_SC_ONLY.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
    }

    private static void requireReason(AdminWalletAdjustCommand command) {
        if (command.getReason() == null || command.getReason().isBlank()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.REASON_REQUIRED.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        if (command.getReason().trim().length() > WalletAdminLimits.ADJUST_REASON_MAX) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
    }

    private static void requireIdemKey(AdminWalletAdjustCommand command) {
        String idemKey = command.getIdempotencyKey();
        if (idemKey == null || idemKey.isBlank() || idemKey.length() > WalletAdminLimits.IDEM_KEY_MAX) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    ApiMessages.IDEMPOTENCY_KEY_REQUIRED.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
    }
}
