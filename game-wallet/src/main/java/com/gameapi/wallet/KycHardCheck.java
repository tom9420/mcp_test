package com.gameapi.wallet;

/**
 * Reserved KYC hard-check switch. Batch 1 default is off; KYC module is not implemented.
 */
public final class KycHardCheck {

    public static final String STATUS_NONE = "NONE";

    private final boolean enabled;

    public KycHardCheck(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String statusForDisplay() {
        return STATUS_NONE;
    }
}
