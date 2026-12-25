package com.gameapi.wallet.service;

import com.gameapi.wallet.model.dto.TxPageDTO;
import com.gameapi.wallet.model.dto.UserTxItemDTO;
import com.gameapi.wallet.model.dto.UserTxQueryCommand;
import com.gameapi.wallet.model.dto.WalletTxItemDTO;
import com.gameapi.wallet.model.dto.WalletTxQueryCommand;

/** 只读查询当前用户资金历史与个人中心交易记录。 */
public class WalletQueryService {

    private final WalletHistoryQueryService historyQuery;
    private final UserHistoryQueryService userHistoryQuery;

    /**
     * 构造只读查询服务。
     *
     * @param queryStore 查询存储
     * @param catalogLookup 游戏目录
     */
    public WalletQueryService(WalletQueryStore queryStore, GameCatalogLookup catalogLookup) {
        this.historyQuery = new WalletHistoryQueryService(queryStore);
        this.userHistoryQuery = new UserHistoryQueryService(queryStore, catalogLookup);
    }

    /**
     * 查询当前用户资金历史。
     *
     * @param command 查询命令
     * @return 分页流水
     */
    public TxPageDTO<WalletTxItemDTO> walletTransactions(WalletTxQueryCommand command) {
        return historyQuery.walletTransactions(command);
    }

    /**
     * 查询当前用户个人中心交易记录。
     *
     * @param command 查询命令
     * @return 分页记录
     */
    public TxPageDTO<UserTxItemDTO> userTransactions(UserTxQueryCommand command) {
        return userHistoryQuery.userTransactions(command);
    }
}
