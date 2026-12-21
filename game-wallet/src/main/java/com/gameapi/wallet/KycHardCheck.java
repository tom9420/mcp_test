package com.gameapi.wallet;

/** 预留的 KYC 硬校验开关。当前默认关闭，KYC 模块尚未实现。 */
public final class KycHardCheck {

    /** 尚未接入 KYC 时的展示状态。 */
    public static final String STATUS_NONE = "NONE";

    /** 是否启用硬校验。 */
    private final boolean enabled;

    /**
     * 构造 KYC 开关。
     *
     * @param enabled 是否启用
     */
    public KycHardCheck(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 返回是否启用硬校验。
     *
     * @return 启用时为 true
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 返回对外展示的 KYC 状态。
     *
     * @return 展示状态
     */
    public String statusForDisplay() {
        return STATUS_NONE;
    }
}
