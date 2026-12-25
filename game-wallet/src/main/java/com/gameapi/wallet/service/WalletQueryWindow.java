package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.wallet.constant.WalletQueryLimits;
import java.net.HttpURLConnection;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import lombok.Getter;

/** 解析 UTC+0 查询时间窗与分页。 */
public final class WalletQueryWindow {

    private WalletQueryWindow() {
        // 禁止实例化。
    }

    /**
     * 解析资金历史时间窗。date 在未传 start/end 时收成该 UTC 日。
     *
     * @param date UTC 日历日
     * @param start 窗口起点
     * @param end 窗口终点
     * @return 时间窗
     */
    public static Window resolveWallet(String date, String start, String end) {
        if (WalletQueryLimits.hasText(start) || WalletQueryLimits.hasText(end) || !WalletQueryLimits.hasText(date)) {
            return resolve(start, end);
        }
        LocalDate day = parseDate(date);
        Instant startAt = day.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant endAt = day.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return new Window(startAt, endAt);
    }

    /**
     * 解析默认 30 天、最大 90 天的时间窗。
     *
     * @param start 窗口起点
     * @param end 窗口终点
     * @return 时间窗
     */
    public static Window resolve(String start, String end) {
        Instant now = UtcTimes.now();
        Instant endAt = WalletQueryLimits.hasText(end) ? parseInstant(end) : now;
        Instant startAt = WalletQueryLimits.hasText(start)
                ? parseInstant(start)
                : endAt.minus(Duration.ofDays(WalletQueryLimits.DEFAULT_WINDOW_DAYS));
        if (startAt.isAfter(endAt)) {
            throw badRequest();
        }
        if (Duration.between(startAt, endAt).compareTo(Duration.ofDays(WalletQueryLimits.MAX_WINDOW_DAYS)) > 0) {
            throw badRequest();
        }
        return new Window(startAt, endAt);
    }

    /**
     * 规范化页码。
     *
     * @param page 请求页码
     * @return 合法页码
     */
    public static int pageOf(Integer page) {
        int value = page == null ? WalletQueryLimits.DEFAULT_PAGE : page;
        if (value < WalletQueryLimits.DEFAULT_PAGE || value > WalletQueryLimits.MAX_PAGE) {
            throw badRequest();
        }
        return value;
    }

    /**
     * 规范化每页条数。
     *
     * @param pageSize 请求条数
     * @return 合法条数
     */
    public static int pageSizeOf(Integer pageSize) {
        int value = pageSize == null ? WalletQueryLimits.DEFAULT_PAGE_SIZE : pageSize;
        if (value < 1 || value > WalletQueryLimits.MAX_PAGE_SIZE) {
            throw badRequest();
        }
        return value;
    }

    /**
     * 计算偏移量。
     *
     * @param page 页码
     * @param pageSize 每页条数
     * @return 偏移量
     */
    public static int offsetOf(int page, int pageSize) {
        return (page - 1) * pageSize;
    }

    /**
     * 计算下一页。
     *
     * @param page 当前页
     * @param pageSize 每页条数
     * @param total 总条数
     * @return 下一页，没有时为空
     */
    public static Integer nextPage(int page, int pageSize, long total) {
        long seen = (long) page * pageSize;
        if (seen >= total) {
            return null;
        }
        return page + 1;
    }

    static ApiException badRequest() {
        return new ApiException(
                ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }

    static ApiException badRequest(Throwable cause) {
        ApiException failed = badRequest();
        failed.initCause(cause);
        return failed;
    }

    private static Instant parseInstant(String text) {
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException ex) {
            throw badRequest(ex);
        }
    }

    private static LocalDate parseDate(String text) {
        if (text.length() != WalletQueryLimits.DATE_TEXT_LENGTH) {
            throw badRequest();
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException ex) {
            throw badRequest(ex);
        }
    }

    /** 已解析的 UTC 时间窗。 */
    @Getter
    public static final class Window {

        private final Instant startAt;
        private final Instant endAt;

        Window(Instant startAt, Instant endAt) {
            this.startAt = startAt;
            this.endAt = endAt;
        }

        /**
         * 转为 UTC 本地时间，供 DATETIME 比较。
         *
         * @return 起点
         */
        public LocalDateTime startLocal() {
            return LocalDateTime.ofInstant(startAt, ZoneOffset.UTC);
        }

        /**
         * 转为 UTC 本地时间，供 DATETIME 比较。
         *
         * @return 终点
         */
        public LocalDateTime endLocal() {
            return LocalDateTime.ofInstant(endAt, ZoneOffset.UTC);
        }
    }
}
