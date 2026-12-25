package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.WalletAdjustInsert;
import com.gameapi.admin.model.dto.WalletAdjustRecord;
import java.util.Optional;

/** 人工调账单存储。 */
public interface WalletAdjustStore {

    /**
     * 按请求幂等键读取调账单。
     *
     * @param idemKey 请求幂等键
     * @return 调账单
     */
    Optional<WalletAdjustRecord> findByIdemKey(String idemKey);

    /**
     * 插入处理中的调账单。唯一键冲突时返回 false。
     *
     * @param insert 写入参数
     * @return 插入成功时返回 true
     */
    boolean insertProcessing(WalletAdjustInsert insert);

    /**
     * 将调账单标为成功并回写资金结果。
     *
     * @param adjustId 调账单号
     * @param holdId 冻结单号
     * @param ledgerId 流水 ID
     */
    void markSuccess(long adjustId, Long holdId, Long ledgerId);

    /**
     * 将调账单标为失败。
     *
     * @param adjustId 调账单号
     */
    void markFailed(long adjustId);
}
