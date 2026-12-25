package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.WalletTxQueryRequest;
import com.gameapi.boot.api.model.vo.TxPageVO;
import com.gameapi.boot.api.model.vo.WalletTxItemVO;
import com.gameapi.boot.api.web.CurrentUserId;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.wallet.model.dto.TxPageDTO;
import com.gameapi.wallet.model.dto.WalletTxItemDTO;
import com.gameapi.wallet.model.dto.WalletTxQueryCommand;
import com.gameapi.wallet.service.WalletQueryService;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 当前用户资金历史。用户只从 Token 读取。 */
@RestController
@RequiredArgsConstructor
public class WalletTransactionController {

    private final WalletQueryService walletQueryService;

    /**
     * 分页查询当前用户资金历史。
     *
     * @param userId 当前用户 ID
     * @param request 查询参数
     * @return 分页流水
     */
    @GetMapping("/api/wallet/transactions")
    public ApiResponse<TxPageVO<WalletTxItemVO>> transactions(
            @CurrentUserId long userId, WalletTxQueryRequest request) {
        WalletTxQueryCommand command = WalletTxQueryCommand.builder()
                .userId(userId)
                .currency(request.getCurrency())
                .type(request.getType())
                .status(request.getStatus())
                .date(request.getDate())
                .start(request.getStart())
                .end(request.getEnd())
                .page(request.getPage())
                .pageSize(request.getPageSize())
                .build();
        return ApiResponse.ok(toPage(walletQueryService.walletTransactions(command)));
    }

    private static TxPageVO<WalletTxItemVO> toPage(TxPageDTO<WalletTxItemDTO> page) {
        List<WalletTxItemVO> list = new ArrayList<>();
        for (WalletTxItemDTO item : page.getList()) {
            list.add(WalletTxItemVO.builder()
                    .ledgerId(item.getLedgerId())
                    .currency(item.getCurrency())
                    .type(item.getType())
                    .direction(item.getDirection())
                    .amount(item.getAmount())
                    .balanceBefore(item.getBalanceBefore())
                    .balanceAfter(item.getBalanceAfter())
                    .status(item.getStatus())
                    .createdAt(item.getCreatedAt())
                    .bizId(item.getBizId())
                    .build());
        }
        return TxPageVO.<WalletTxItemVO>builder()
                .list(list)
                .total(page.getTotal())
                .page(page.getPage())
                .pageSize(page.getPageSize())
                .nextPage(page.getNextPage())
                .build();
    }
}
