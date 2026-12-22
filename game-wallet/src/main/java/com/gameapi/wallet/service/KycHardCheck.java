package com.gameapi.wallet.service;

/** KYC 尚未接入时的展示状态。 */
public final class KycHardCheck {

    /** 尚未接入 KYC 时的展示状态。 */
    public static final String STATUS_NONE = "NONE";

    /**
     * 返回对外展示的 KYC 状态。
     *
     * @return 展示状态
     */
    public String statusForDisplay() {
        return STATUS_NONE;
    }
}
