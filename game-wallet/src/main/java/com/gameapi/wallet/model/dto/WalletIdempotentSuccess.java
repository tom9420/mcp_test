package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 将幂等单标为成功时写入的结果。 */
@Getter
@Builder
public class WalletIdempotentSuccess {

    /** 幂等单 ID。 */
    private final long id;

    /** 流水 ID，零元可空。 */
    private final Long ledgerId;

    /** 成功后可用余额。 */
    private final long availableAfter;

    /** 结果码或释放关联的 hold ID。 */
    private final String resultCode;

    /** 成功状态，取自幂等状态枚举。 */
    private final int status;

    /** 当前 UTC 时间。 */
    private final LocalDateTime now;
}
