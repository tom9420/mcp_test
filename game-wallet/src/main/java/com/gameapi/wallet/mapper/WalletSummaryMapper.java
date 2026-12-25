package com.gameapi.wallet.mapper;

import com.gameapi.wallet.model.dto.GameSettleOrderRow;
import com.gameapi.wallet.model.dto.VendorTxOrderRow;
import com.gameapi.wallet.model.dto.WalletGameOrderQuery;
import com.gameapi.wallet.model.dto.WalletLedgerBalanceRow;
import com.gameapi.wallet.model.dto.WalletLedgerQuery;
import com.gameapi.wallet.model.dto.WalletLedgerRow;
import com.gameapi.wallet.model.dto.WalletSummaryRow;
import com.gameapi.wallet.model.entity.WalletLedgerEntity;
import java.util.List;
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

    /**
     * 分页读取流水。
     *
     * @param query 查询条件
     * @return 流水投影
     */
    List<WalletLedgerRow> listLedgers(WalletLedgerQuery query);

    /**
     * 统计时间窗内流水条数。
     *
     * @param query 查询条件
     * @return 条数
     */
    long countLedgers(WalletLedgerQuery query);

    /**
     * 读取时间窗内游戏注单。
     *
     * @param query 查询条件
     * @return 注单投影
     */
    List<VendorTxOrderRow> listVendorOrders(WalletGameOrderQuery query);

    /**
     * 按流水 ID 批量读取可用余额。
     *
     * @param userId 用户 ID
     * @param ledgerIds 流水 ID
     * @return 余额投影
     */
    List<WalletLedgerBalanceRow> listLedgerBalances(
            @Param("userId") long userId, @Param("ledgerIds") List<Long> ledgerIds);

    /**
     * 读取时间窗内游戏结算单。
     *
     * @param query 查询条件
     * @return 结算单投影
     */
    List<GameSettleOrderRow> listSettleOrders(WalletGameOrderQuery query);
}
