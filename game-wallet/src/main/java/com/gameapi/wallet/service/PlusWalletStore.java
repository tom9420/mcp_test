package com.gameapi.wallet.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.shard.context.WalletShardContext;
import com.gameapi.wallet.mapper.WalletAccountMapper;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import com.gameapi.wallet.model.dto.WalletSnapshot;
import com.gameapi.wallet.model.dto.WalletSummaryRow;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.function.Supplier;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 持久化钱包。动态表名改写后 SQL 使用 wallet_xx 前缀。 */
public final class PlusWalletStore implements WalletStore {

    /** 账户 Mapper。 */
    private final WalletAccountMapper accountMapper;

    /** 偏好 Mapper。 */
    private final WalletPreferenceMapper preferenceMapper;

    /** 摘要 Mapper。 */
    private final WalletSummaryMapper summaryMapper;

    /** 路由事务模板。 */
    private final TransactionTemplate walletRoutingTx;

    /**
     * 构造钱包存储。
     *
     * @param accountMapper 账户 Mapper
     * @param preferenceMapper 偏好 Mapper
     * @param summaryMapper 摘要 Mapper
     * @param walletRoutingTx 路由事务管理器
     */
    public PlusWalletStore(
            WalletAccountMapper accountMapper,
            WalletPreferenceMapper preferenceMapper,
            WalletSummaryMapper summaryMapper,
            PlatformTransactionManager walletRoutingTx) {
        this.accountMapper = accountMapper;
        this.preferenceMapper = preferenceMapper;
        this.summaryMapper = summaryMapper;
        this.walletRoutingTx = new TransactionTemplate(walletRoutingTx);
    }

    /**
     * 若不存在则开通零余额钱包。
     *
     * @param userId 用户 ID
     * @return 钱包快照
     */
    @Override
    public WalletSnapshot openIfAbsent(long userId) {
        return inWalletTx(userId, () -> {
            LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
            int status = AccountStatus.NORMAL.code();
            accountMapper.upsertZeroAccount(userId, WalletCurrency.GC.name(), status, now);
            accountMapper.upsertZeroAccount(userId, WalletCurrency.SC.name(), status, now);
            preferenceMapper.upsertDefaultPreference(userId, WalletCurrency.GC.name(), now);
            return loadInContext(userId);
        });
    }

    /**
     * 读取钱包快照。
     *
     * @param userId 用户 ID
     * @return 钱包快照
     */
    @Override
    public WalletSnapshot load(long userId) {
        return inWalletContext(userId, () -> loadInContext(userId));
    }

    /**
     * 切换展示币种。
     *
     * @param userId 用户 ID
     * @param currency 目标币种
     * @return 更新后的快照
     */
    @Override
    public WalletSnapshot switchCurrency(long userId, WalletCurrency currency) {
        return inWalletTx(userId, () -> {
            loadInContext(userId);
            preferenceMapper.updateCurrency(
                    userId, currency.name(), LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC));
            return loadInContext(userId);
        });
    }

    private WalletSnapshot loadInContext(long userId) {
        WalletSummaryRow row = summaryMapper.loadSummary(userId, WalletCurrency.GC.name(), WalletCurrency.SC.name());
        if (row == null || row.getGcAvailable() == null) {
            throw new IllegalStateException(ApiMessages.WALLET_ACCOUNT_NOT_FOUND.text());
        }
        long sc = row.getScAvailable() == null ? 0L : row.getScAvailable();
        long locked = row.getLockedSc() == null ? 0L : row.getLockedSc();
        WalletCurrency currency = row.getCurrentCurrency() == null
                ? WalletCurrency.GC
                : WalletCurrency.fromCode(row.getCurrentCurrency());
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
