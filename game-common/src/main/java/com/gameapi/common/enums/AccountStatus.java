package com.gameapi.common.enums;

/** 账户与钱包行状态，对应 DDL 注释：1 表示正常。 */
public enum AccountStatus {
    /** 正常可用。 */
    NORMAL(1);

    /** 落库状态值。 */
    private final int statusCode;

    AccountStatus(int statusCode) {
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
