package com.gameapi.wallet;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiFields;
import com.gameapi.common.HttpStatuses;
import com.gameapi.common.WalletCurrencies;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Opens zero-balance wallets, returns summaries, and switches display currency without conversion.
 */
public class WalletService {

    private static final int SC_SCALE = 2;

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
                    ApiCodes.WALLET_SUMMARY_FAILED, "wallet summary failed", HttpStatuses.INTERNAL_ERROR);
            failed.initCause(ex);
            throw failed;
        }
    }

    public Map<String, Object> switchCurrency(long userId, String currency) {
        if (!WalletCurrencies.isSupported(currency)) {
            throw new ApiException(ApiCodes.BAD_REQUEST, "currency must be GC or SC", HttpStatuses.BAD_REQUEST);
        }
        WalletSnapshot before = walletStore.load(userId);
        WalletSnapshot after = walletStore.switchCurrency(userId, currency);
        if (before.getGcAvailable() != after.getGcAvailable()
                || before.getScAvailable() != after.getScAvailable()
                || before.getLockedSc() != after.getLockedSc()) {
            throw new ApiException(
                    ApiCodes.INTERNAL_ERROR, "currency switch must not convert balances",
                    HttpStatuses.INTERNAL_ERROR);
        }
        return toSummary(after);
    }

    public boolean kycHardCheckEnabled() {
        return kycHardCheck.isEnabled();
    }

    private Map<String, Object> toSummary(WalletSnapshot snapshot) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put(ApiFields.GC_BALANCE, formatGc(snapshot.getGcAvailable()));
        data.put(ApiFields.SC_BALANCE, formatSc(snapshot.getScAvailable()));
        data.put(ApiFields.LOCKED_SC_BALANCE, formatSc(snapshot.getLockedSc()));
        data.put(ApiFields.CURRENT_CURRENCY, snapshot.getCurrentCurrency());
        data.put(ApiFields.KYC_STATUS, kycHardCheck.statusForDisplay());
        return data;
    }

    static String formatGc(long amount) {
        return Long.toString(amount);
    }

    static String formatSc(long minorUnits) {
        return BigDecimal.valueOf(minorUnits, SC_SCALE).setScale(SC_SCALE, RoundingMode.UNNECESSARY).toPlainString();
    }
}
