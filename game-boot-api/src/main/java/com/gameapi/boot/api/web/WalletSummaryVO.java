package com.gameapi.boot.api.web;

import com.gameapi.common.WalletCurrency;
import com.gameapi.wallet.WalletSummaryDTO;
import lombok.Builder;
import lombok.Getter;

/** 钱包摘要响应。字段统一小驼峰。 */
@Getter
@Builder
public class WalletSummaryVO {

    /** GC 可用余额。 */
    private final String gcBalance;

    /** SC 可用余额。 */
    private final String scBalance;

    /** 锁定 SC 余额。 */
    private final String lockedScBalance;

    /** 当前展示币种。 */
    private final WalletCurrency currentCurrency;

    /** KYC 展示状态。 */
    private final String kycStatus;

    /**
     * 从服务层摘要构造响应。
     *
     * @param dto 钱包摘要
     * @return 响应视图
     */
    public static WalletSummaryVO from(WalletSummaryDTO dto) {
        return WalletSummaryVO.builder()
                .gcBalance(dto.getGcBalance())
                .scBalance(dto.getScBalance())
                .lockedScBalance(dto.getLockedScBalance())
                .currentCurrency(dto.getCurrentCurrency())
                .kycStatus(dto.getKycStatus())
                .build();
    }
}
