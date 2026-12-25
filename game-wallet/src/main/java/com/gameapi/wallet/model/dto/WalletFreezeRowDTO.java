package com.gameapi.wallet.model.dto;

import com.gameapi.common.util.UtcTimes;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.Builder;
import lombok.Getter;

/** 一条冻结或解冻成功记录。金额保持最小单位。 */
@Getter
@Builder
public class WalletFreezeRowDTO {

    /** 幂等单 ID。 */
    private final long id;

    /** 业务类型。 */
    private final String bizType;

    /** 业务单号或关联 hold。 */
    private final String bizId;

    /** 释放关联的 hold ID，可空。 */
    private final String resultCode;

    /** 金额最小单位。 */
    private final long amount;

    /** 资金方向。 */
    private final int direction;

    /** 释放原因，可空。 */
    private final String reason;

    /** 创建时间。 */
    private final LocalDateTime createdAt;

    /** 时间窗内已释放金额，最小单位。 */
    private final long releasedAmount;

    /**
     * 返回 UTC+0 创建时间。
     *
     * @return UTC ISO-8601 时间，创建时间为空时返回 null
     */
    public String createdAtUtc() {
        if (createdAt == null) {
            return null;
        }
        return UtcTimes.format(createdAt.toInstant(ZoneOffset.UTC));
    }

    /**
     * 判断资金方向是否匹配。
     *
     * @param directionCode 方向码
     * @return 匹配时返回 true
     */
    public boolean directionIs(int directionCode) {
        return direction == directionCode;
    }

    /**
     * 读取释放关联的 hold ID。无法解析时回退到本行 ID。
     *
     * @return hold ID
     */
    public long holdIdOrSelf() {
        if (resultCode == null || resultCode.isBlank()) {
            return id;
        }
        try {
            return Long.parseLong(resultCode);
        } catch (NumberFormatException ex) {
            return id;
        }
    }
}
