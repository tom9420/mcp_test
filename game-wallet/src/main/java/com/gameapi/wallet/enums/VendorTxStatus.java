package com.gameapi.wallet.enums;

/** 第三方资金回调单状态，对齐 vendor_tx_order.status。 */
public enum VendorTxStatus {
    /** 处理中。 */
    PROCESSING(1),
    /** 成功。 */
    SUCCESS(2),
    /** 失败。 */
    FAILED(3),
    /** 取消占位。 */
    CANCEL_PLACEHOLDER(4);

    private final int statusCode;

    VendorTxStatus(int statusCode) {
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
