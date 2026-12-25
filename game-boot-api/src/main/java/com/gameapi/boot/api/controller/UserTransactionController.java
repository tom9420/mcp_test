package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.UserTxQueryRequest;
import com.gameapi.boot.api.model.vo.TxPageVO;
import com.gameapi.boot.api.model.vo.UserTxItemVO;
import com.gameapi.boot.api.web.CurrentUserId;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.wallet.model.dto.TxPageDTO;
import com.gameapi.wallet.model.dto.UserTxItemDTO;
import com.gameapi.wallet.model.dto.UserTxQueryCommand;
import com.gameapi.wallet.service.WalletQueryService;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 个人中心交易记录。用户只从 Token 读取。 */
@RestController
@RequiredArgsConstructor
public class UserTransactionController {

    private final WalletQueryService walletQueryService;

    /**
     * 分页查询当前用户交易记录。
     *
     * @param userId 当前用户 ID
     * @param request 查询参数
     * @return 分页记录
     */
    @GetMapping("/api/user/transactions")
    public ApiResponse<TxPageVO<UserTxItemVO>> transactions(@CurrentUserId long userId, UserTxQueryRequest request) {
        UserTxQueryCommand command = UserTxQueryCommand.builder()
                .userId(userId)
                .type(request.getType())
                .status(request.getStatus())
                .gameCategory(request.getGameCategory())
                .gameName(request.getGameName())
                .start(request.getStart())
                .end(request.getEnd())
                .page(request.getPage())
                .pageSize(request.getPageSize())
                .build();
        return ApiResponse.ok(toPage(walletQueryService.userTransactions(command)));
    }

    private static TxPageVO<UserTxItemVO> toPage(TxPageDTO<UserTxItemDTO> page) {
        List<UserTxItemVO> list = new ArrayList<>();
        for (UserTxItemDTO item : page.getList()) {
            list.add(toItem(item));
        }
        return TxPageVO.<UserTxItemVO>builder()
                .list(list)
                .total(page.getTotal())
                .page(page.getPage())
                .pageSize(page.getPageSize())
                .nextPage(page.getNextPage())
                .build();
    }

    private static UserTxItemVO toItem(UserTxItemDTO item) {
        return UserTxItemVO.builder()
                .type(item.getType())
                .ledgerId(item.getLedgerId())
                .currency(item.getCurrency())
                .redeemAction(item.getRedeemAction())
                .amount(item.getAmount())
                .roundId(item.getRoundId())
                .gameCategory(item.getGameCategory())
                .gameName(item.getGameName())
                .betAmount(item.getBetAmount())
                .winAmount(item.getWinAmount())
                .balanceBefore(item.getBalanceBefore())
                .balanceAfter(item.getBalanceAfter())
                .status(item.getStatus())
                .createdAt(item.getCreatedAt())
                .bizId(item.getBizId())
                .build();
    }
}
