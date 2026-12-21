package com.gameapi.wallet;

import lombok.Getter;
import lombok.Setter;

/**
 * Joined wallet summary projection. Not an API view object.
 */
@Getter
@Setter
public class WalletSummaryRow {

    private Long gcAvailable;
    private Long scAvailable;
    private Long lockedSc;
    private String currentCurrency;
}
