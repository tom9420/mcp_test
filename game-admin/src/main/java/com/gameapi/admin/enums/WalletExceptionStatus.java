package com.gameapi.admin.enums;

/** 异常账务队列状态。 */
public enum WalletExceptionStatus {
    /** 待处理。 */
    PENDING(1),
    /** 已处理。 */
    PROCESSED(2);

    private final int statusCode;

    WalletExceptionStatus(int statusCode) {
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
