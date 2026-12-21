package com.gameapi.wallet;

import com.gameapi.common.AccountStatuses;
import com.gameapi.common.ApiMessages;
import com.gameapi.common.WalletCurrencies;
import com.gameapi.common.UtcTimes;
import com.gameapi.shard.WalletShardContext;
import com.gameapi.wallet.mapper.WalletAccountMapper;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.function.Supplier;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wallet persistence via MyBatis-Plus. SQL uses wallet_xx prefixes after dynamic table rewrite.
 */
public final class PlusWalletStore implements WalletStore {

    private final WalletAccountMapper accountMapper;
    private final WalletPreferenceMapper preferenceMapper;
    private final WalletSummaryMapper summaryMapper;
    private final TransactionTemplate walletRoutingTx;

    public PlusWalletStore(WalletAccountMapper accountMapper, WalletPreferenceMapper preferenceMapper,
            WalletSummaryMapper summaryMapper, PlatformTransactionManager walletRoutingTx) {
        this.accountMapper = accountMapper;
        this.preferenceMapper = preferenceMapper;
        this.summaryMapper = summaryMapper;
        this.walletRoutingTx = new TransactionTemplate(walletRoutingTx);
    }

    @Override
    public WalletSnapshot openIfAbsent(long userId) {
        return inWalletTx(userId, () -> {
            LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
            accountMapper.upsertZeroAccount(userId, WalletCurrencies.GC, AccountStatuses.NORMAL, now);
            accountMapper.upsertZeroAccount(userId, WalletCurrencies.SC, AccountStatuses.NORMAL, now);
            preferenceMapper.upsertDefaultPreference(userId, WalletCurrencies.GC, now);
            return loadInContext(userId);
        });
    }

    @Override
    public WalletSnapshot load(long userId) {
        return inWalletContext(userId, () -> loadInContext(userId));
    }

    @Override
    public WalletSnapshot switchCurrency(long userId, String currency) {
        return inWalletTx(userId, () -> {
            loadInContext(userId);
            preferenceMapper.updateCurrency(
                    userId, currency, LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC));
            return loadInContext(userId);
        });
    }

    private WalletSnapshot loadInContext(long userId) {
        WalletSummaryRow row = summaryMapper.loadSummary(userId, WalletCurrencies.GC, WalletCurrencies.SC);
        if (row == null || row.getGcAvailable() == null) {
            throw new IllegalStateException(ApiMessages.WALLET_ACCOUNT_NOT_FOUND);
        }
        long sc = row.getScAvailable() == null ? 0L : row.getScAvailable();
        long locked = row.getLockedSc() == null ? 0L : row.getLockedSc();
        String currency = row.getCurrentCurrency() == null ? WalletCurrencies.GC : row.getCurrentCurrency();
        return new WalletSnapshot(userId, row.getGcAvailable(), sc, locked, currency);
    }

    private <T> T inWalletTx(long userId, Supplier<T> work) {
        return inWalletContext(userId, () -> walletRoutingTx.execute(status -> work.get()));
    }

    private <T> T inWalletContext(long userId, Supplier<T> work) {
        WalletShardContext.setUserId(userId);
        try {
            return work.get();
        } finally {
            WalletShardContext.clear();
        }
    }
}
