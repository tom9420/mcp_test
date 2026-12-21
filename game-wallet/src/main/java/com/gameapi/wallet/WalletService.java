package com.gameapi.wallet;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Opens zero-balance wallets, returns summaries, and switches display currency without conversion.
 */
public class WalletService {

    private final WalletStore walletStore;
    private final KycHardCheck kycHardCheck;

    public WalletService(WalletStore walletStore, KycHardCheck kycHardCheck) {
        this.walletStore = walletStore;
        this.kycHardCheck = kycHardCheck;
    }

    public Map<String, Object> openInternal(long userId) {
        return toSummary(walletStore.openIfAbsent(userId));
    }

    public Map<String, Object> summary(long userId) {
        try {
            return toSummary(walletStore.load(userId));
        } catch (RuntimeException ex) {
            ApiException failed = new ApiException(
                    ApiCodes.WALLET_SUMMARY_FAILED, "wallet summary failed", 500);
            failed.initCause(ex);
            throw failed;
        }
    }

    public Map<String, Object> switchCurrency(long userId, String currency) {
        if (!"GC".equals(currency) && !"SC".equals(currency)) {
            throw new ApiException(ApiCodes.BAD_REQUEST, "currency must be GC or SC", 400);
        }
        WalletSnapshot before = walletStore.load(userId);
        WalletSnapshot after = walletStore.switchCurrency(userId, currency);
        if (before.getGcAvailable() != after.getGcAvailable()
                || before.getScAvailable() != after.getScAvailable()
                || before.getLockedSc() != after.getLockedSc()) {
            throw new ApiException(ApiCodes.INTERNAL_ERROR, "currency switch must not convert balances", 500);
        }
        return toSummary(after);
    }

    public boolean kycHardCheckEnabled() {
        return kycHardCheck.isEnabled();
    }

    private Map<String, Object> toSummary(WalletSnapshot snapshot) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("gc_balance", formatGc(snapshot.getGcAvailable()));
        data.put("sc_balance", formatSc(snapshot.getScAvailable()));
        data.put("locked_sc_balance", formatSc(snapshot.getLockedSc()));
        data.put("current_currency", snapshot.getCurrentCurrency());
        data.put("kyc_status", kycHardCheck.statusForDisplay());
        return data;
    }

    static String formatGc(long amount) {
        return Long.toString(amount);
    }

    static String formatSc(long minorUnits) {
        return BigDecimal.valueOf(minorUnits, 2).setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }
}
