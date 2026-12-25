package com.gameapi.boot.api.service;

import com.gameapi.wallet.model.dto.WalletFreezePageDTO;
import com.gameapi.wallet.model.dto.WalletFreezePageQueryDTO;
import com.gameapi.wallet.model.dto.WalletSnapshot;
import com.gameapi.wallet.service.WalletFreezeQueryService;
import com.gameapi.wallet.service.WalletService;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 后台用户详情与冻结查询使用的钱包只读入口。 */
@Component
@RequiredArgsConstructor
public class AdminUserWalletSupport {

    private final WalletService walletService;
    private final WalletFreezeQueryService freezeQueryService;

    /**
     * 读取钱包快照。未开户返回空。
     *
     * @param userId 用户 ID
     * @return 快照
     */
    public Optional<WalletSnapshot> findSnapshot(long userId) {
        return walletService.findSnapshot(userId);
    }

    /**
     * 规范化冻结时间窗。
     *
     * @param start 起点
     * @param end 终点
     * @return 起点与终点
     */
    public LocalDateTime[] window(LocalDateTime start, LocalDateTime end) {
        return freezeQueryService.window(start, end);
    }

    /**
     * 分页读取冻结明细。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    public WalletFreezePageDTO freezePage(WalletFreezePageQueryDTO query) {
        return freezeQueryService.page(query);
    }
}
