package com.gameapi.common;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Business timestamps are UTC+0, serialized as ISO-8601 with a trailing Z.
 */
public final class UtcTimes {

    public static final ZoneOffset OFFSET = ZoneOffset.UTC;

    private static final DateTimeFormatter ISO_UTC = DateTimeFormatter.ISO_INSTANT;

    private static volatile Clock utcClock = Clock.systemUTC();

    private UtcTimes() {
    }

    public static Instant now() {
        return utcClock.instant();
    }

    public static String format(Instant instant) {
        return ISO_UTC.format(instant);
    }

    public static String nowIso() {
        return format(now());
    }

    public static Clock clock() {
        return utcClock;
    }

    static void useClock(Clock next) {
        utcClock = next;
    }

    static void resetClock() {
        utcClock = Clock.systemUTC();
    }
}
