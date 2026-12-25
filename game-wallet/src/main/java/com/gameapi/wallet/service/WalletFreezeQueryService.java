package com.gameapi.wallet.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.wallet.constant.WalletFreezeLimits;
import com.gameapi.wallet.model.dto.WalletFreezeItemDTO;
import com.gameapi.wallet.model.dto.WalletFreezePageDTO;
import com.gameapi.wallet.model.dto.WalletFreezePageQueryDTO;
import com.gameapi.wallet.model.dto.WalletFreezeQueryDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import com.gameapi.wallet.model.dto.WalletSnapshot;
import java.net.HttpURLConnection;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/** 只读当前 SC frozen 合计与 hold/release 明细。 */
public final class WalletFreezeQueryService {

    private final WalletStore walletStore;
    private final WalletFreezeQueryStore freezeQueryStore;

    /**
     * 构造冻结查询服务。
     *
     * @param walletStore 钱包存储
     * @param freezeQueryStore 冻结明细存储
     */
    public WalletFreezeQueryService(WalletStore walletStore, WalletFreezeQueryStore freezeQueryStore) {
        this.walletStore = walletStore;
        this.freezeQueryStore = freezeQueryStore;
    }

    /**
     * 读取当前 SC frozen 合计。钱包不存在时失败，不清零。
     *
     * @param userId 用户 ID
     * @return 两位小数
     */
    public String currentInternalFreeze(long userId) {
        try {
            WalletSnapshot snapshot = walletStore.load(userId);
            return WalletAmountFormat.sc(snapshot.getLockedSc());
        } catch (IllegalStateException ex) {
            throw summaryFailed(ex);
        }
    }

    /**
     * 分页读取冻结明细。
     *
     * @param query 分页条件
     * @return 分页结果
     */
    public WalletFreezePageDTO page(WalletFreezePageQueryDTO query) {
        String freeze = currentInternalFreeze(query.getUserId());
        String status = WalletFreezeViews.requireStatus(query.getStatus());
        int offset = (query.getPage() - 1) * query.getPageSize();
        WalletFreezeQueryDTO storeQuery = WalletFreezeQueryDTO.builder()
                .userId(query.getUserId())
                .startAt(query.getStartAt())
                .endAt(query.getEndAt())
                .status(status)
                .offset(offset)
                .limit(query.getPageSize())
                .build();
        long total = freezeQueryStore.countHoldRelease(storeQuery);
        List<WalletFreezeRowDTO> rows = freezeQueryStore.listHoldRelease(storeQuery);
        List<WalletFreezeItemDTO> items = WalletFreezeViews.toItems(rows);
        return WalletFreezePageDTO.builder()
                .list(items)
                .total(total)
                .internalFreeze(freeze)
                .build();
    }

    /**
     * 规范化时间窗。缺省 30 天，最大 90 天。
     *
     * @param start 起点，可空
     * @param end 终点，可空
     * @return 起点与终点
     */
    public LocalDateTime[] window(LocalDateTime start, LocalDateTime end) {
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        LocalDateTime endAt = end == null ? now.plusSeconds(1L) : end;
        LocalDateTime startAt = start == null ? endAt.minusDays(WalletFreezeLimits.DEFAULT_WINDOW_DAYS) : start;
        if (!startAt.isBefore(endAt)) {
            throw bad("start must be before end");
        }
        if (WalletFreezeLimits.windowTooLong(startAt, endAt)) {
            throw bad("time window exceeds 90 days");
        }
        return new LocalDateTime[] {startAt, endAt};
    }

    private static ApiException summaryFailed(IllegalStateException cause) {
        ApiException failed = new ApiException(
                ApiCodes.WALLET_SUMMARY_FAILED,
                ApiMessages.WALLET_SUMMARY_FAILED.text(),
                HttpURLConnection.HTTP_INTERNAL_ERROR);
        failed.initCause(cause);
        return failed;
    }

    static ApiException bad(String message) {
        return new ApiException(ApiCodes.BAD_REQUEST, message, HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
