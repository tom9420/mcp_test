package com.gameapi.wallet;

import com.gameapi.wallet.mapper.WalletAccountMapper;
import com.gameapi.wallet.mapper.WalletPreferenceMapper;
import com.gameapi.wallet.mapper.WalletSummaryMapper;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.PlatformTransactionManager;

/** 聚合钱包 Mapper 与路由事务，避免配置方法参数过多。 */
@Getter
@RequiredArgsConstructor
public class WalletPersistenceSupport {

    /** 账户 Mapper。 */
    private final ObjectProvider<WalletAccountMapper> accountMapper;

    /** 偏好 Mapper。 */
    private final ObjectProvider<WalletPreferenceMapper> preferenceMapper;

    /** 摘要 Mapper。 */
    private final ObjectProvider<WalletSummaryMapper> summaryMapper;

    /** 路由事务管理器。 */
    private final ObjectProvider<PlatformTransactionManager> walletRoutingTx;

    /**
     * 在依赖齐全时创建 JDBC 钱包存储。
     *
     * @return 钱包存储
     */
    public WalletStore jdbcStore() {
        WalletAccountMapper accounts = accountMapper.getIfAvailable();
        WalletPreferenceMapper preferences = preferenceMapper.getIfAvailable();
        WalletSummaryMapper summaries = summaryMapper.getIfAvailable();
        PlatformTransactionManager routingTx = walletRoutingTx.getIfAvailable();
        if (accounts == null || preferences == null || summaries == null || routingTx == null) {
            throw new IllegalStateException("jdbc wallet store requires wallet datasources and mappers");
        }
        return new PlusWalletStore(accounts, preferences, summaries, routingTx);
    }
}
