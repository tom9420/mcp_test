package com.gameapi.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gameapi.common.util.UtcTimes;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** UTC+0 时间格式验收。 */
class UtcTimesTest {

    @Test
    void formatUsesUtcInstantWithZuluSuffix() {
        Instant instant = Instant.parse("2026-12-21T08:54:00Z");
        assertEquals("2026-12-21T08:54:00Z", UtcTimes.format(instant));
    }

    @Test
    void nowIsoEndsWithZ() {
        assertTrue(UtcTimes.nowIso().endsWith("Z"));
    }
}
