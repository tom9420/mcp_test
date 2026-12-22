package com.gameapi.wallet.enums;

/** 钱包幂等单状态。 */
public enum WalletIdempotentStatus {
    /** 处理中。 */
    PROCESSING(1),
    /** 成功。 */
    SUCCESS(2),
    /** 失败。 */
    FAILED(3);

    private final int statusCode;

    WalletIdempotentStatus(int statusCode) {
        this.statusCode = statusCode;
    }

    /**
     * 返回落库状态值。
     *
     * @return 状态码
     */
    public int code() {
        return statusCode;
    }
}
