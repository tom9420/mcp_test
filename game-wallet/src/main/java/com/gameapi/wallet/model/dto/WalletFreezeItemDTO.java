package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 后台内部冻结明细元素。 */
@Getter
@Builder
public class WalletFreezeItemDTO {

    /** 冻结幂等单 ID。 */
    private final long holdId;

    /** 业务类型。 */
    private final String bizType;

    /** SC 两位小数。 */
    private final String amount;

    /** 锁定中或已释放。 */
    private final String status;

    /** 解冻原因，冻结行为空。 */
    private final String reason;

    /** 创建时间 UTC+0。 */
    private final String createdAt;
}
