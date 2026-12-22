package com.gameapi.wallet.mapper;

import com.gameapi.wallet.model.dto.WalletSummaryRow;
import com.gameapi.wallet.model.entity.WalletLedgerEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 钱包摘要与流水访问。SQL 写在 XML 中，禁止使用 ${}。 */
@Mapper
public interface WalletSummaryMapper {

    /**
     * 读取钱包摘要投影。
     *
     * @param userId 用户 ID
     * @param gc GC 币种代码
     * @param sc SC 币种代码
     * @return 摘要投影
     */
    WalletSummaryRow loadSummary(@Param("userId") long userId, @Param("gc") String gc, @Param("sc") String sc);

    /**
     * 插入一条流水。
     *
     * @param row 流水
     * @return 影响行数
     */
    int insertLedger(WalletLedgerEntity row);

    /**
     * 按流水 ID 读取首次成功后的余额快照。
     *
     * @param ledgerId 流水 ID
     * @return 流水
     */
    WalletLedgerEntity findLedgerById(@Param("ledgerId") long ledgerId);
}
