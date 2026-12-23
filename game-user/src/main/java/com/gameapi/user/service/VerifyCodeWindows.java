package com.gameapi.user.service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/** UTC+0 小时窗与日窗。日切在 UTC+0 次日 0 点。 */
public final class VerifyCodeWindows {

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("yyyyMMddHH");

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final int SECONDS_PER_MINUTE = 60;

    private static final int SECONDS_PER_HOUR = 3600;

    private static final int SECONDS_PER_DAY = 86400;

    private VerifyCodeWindows() {
        // 禁止实例化。
    }

    /**
     * 当前 UTC 小时剩余秒数，至少 1 秒。
     *
     * @param now 当前时刻
     * @return TTL 秒
     */
    public static int hourTtlSeconds(Instant now) {
        ZonedDateTime utc = now.atZone(ZoneOffset.UTC);
        int elapsed = utc.getMinute() * SECONDS_PER_MINUTE + utc.getSecond();
        return Math.max(1, SECONDS_PER_HOUR - elapsed);
    }

    /**
     * 当前 UTC 日剩余秒数，至少 1 秒。
     *
     * @param now 当前时刻
     * @return TTL 秒
     */
    public static int dayTtlSeconds(Instant now) {
        ZonedDateTime utc = now.atZone(ZoneOffset.UTC);
        int elapsed = utc.getHour() * SECONDS_PER_HOUR + utc.getMinute() * SECONDS_PER_MINUTE + utc.getSecond();
        return Math.max(1, SECONDS_PER_DAY - elapsed);
    }

    /**
     * UTC 小时戳。
     *
     * @param now 当前时刻
     * @return yyyyMMddHH
     */
    public static String hourStamp(Instant now) {
        return HOUR.format(now.atZone(ZoneOffset.UTC));
    }

    /**
     * UTC 日戳。
     *
     * @param now 当前时刻
     * @return yyyyMMdd
     */
    public static String dayStamp(Instant now) {
        return DAY.format(now.atZone(ZoneOffset.UTC));
    }
}
