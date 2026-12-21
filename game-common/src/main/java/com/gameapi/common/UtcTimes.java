package com.gameapi.common;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** 业务时间戳使用 UTC+0，序列化为带 Z 的 ISO-8601。 */
public final class UtcTimes {

    /** UTC 偏移。 */
    public static final ZoneOffset OFFSET = ZoneOffset.UTC;

    /** ISO_UTC。 */
    private static final DateTimeFormatter ISO_UTC = DateTimeFormatter.ISO_INSTANT;

    /** 当前 UTC 时钟，测试可替换。 */
    private static volatile Clock utcClock = Clock.systemUTC();

    private UtcTimes() {
        // 禁止实例化。
    }

    /**
     * 返回当前 UTC 时刻。
     *
     * @return 当前时刻
     */
    public static Instant now() {
        return utcClock.instant();
    }

    /**
     * 将时刻格式化为 UTC ISO-8601。
     *
     * @param instant 时刻
     * @return 格式化字符串
     */
    public static String format(Instant instant) {
        return ISO_UTC.format(instant);
    }

    /**
     * 返回当前 UTC ISO-8601 字符串。
     *
     * @return 当前时间字符串
     */
    public static String nowIso() {
        return format(now());
    }

    /**
     * 返回当前时钟。
     *
     * @return UTC 时钟
     */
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
