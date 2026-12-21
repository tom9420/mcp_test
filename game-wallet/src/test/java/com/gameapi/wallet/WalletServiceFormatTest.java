package com.gameapi.wallet;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WalletServiceFormatTest {

    @Test
    void gcFormatsAsInteger() {
        assertEquals("0", WalletService.formatGc(0L));
    }

    @Test
    void scFormatsWithTwoDecimals() {
        assertEquals("0.00", WalletService.formatSc(0L));
    }
}
