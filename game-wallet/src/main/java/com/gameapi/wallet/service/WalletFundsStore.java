package com.gameapi.wallet.service;

import com.gameapi.wallet.model.dto.WalletFundsCommand;
import com.gameapi.wallet.model.dto.WalletFundsResult;

/** 内部入账、扣减、冻结与释放的持久化。 */
public interface WalletFundsStore {

    /**
     * 执行一笔资金动作。
     *
     * @param command 规范化命令
     * @return 成功结果
     */
    WalletFundsResult apply(WalletFundsCommand command);
}
