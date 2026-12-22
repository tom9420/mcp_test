package com.gameapi.wallet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 钱包金额展示格式验收。 */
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
