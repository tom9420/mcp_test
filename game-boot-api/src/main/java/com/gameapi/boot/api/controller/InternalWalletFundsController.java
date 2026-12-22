package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.CreditWalletRequest;
import com.gameapi.boot.api.model.request.HoldWalletRequest;
import com.gameapi.boot.api.model.request.ReleaseWalletRequest;
import com.gameapi.boot.api.model.vo.WalletCreditVO;
import com.gameapi.boot.api.model.vo.WalletHoldVO;
import com.gameapi.boot.api.model.vo.WalletReleaseVO;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.wallet.model.dto.WalletCreditCommand;
import com.gameapi.wallet.model.dto.WalletCreditDTO;
import com.gameapi.wallet.model.dto.WalletHoldCommand;
import com.gameapi.wallet.model.dto.WalletHoldDTO;
import com.gameapi.wallet.model.dto.WalletReleaseCommand;
import com.gameapi.wallet.model.dto.WalletReleaseDTO;
import com.gameapi.wallet.service.WalletFundsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 内部入账、扣减、冻结与释放。 */
@RestController
@RequiredArgsConstructor
public class InternalWalletFundsController {

    private final WalletFundsService walletFundsService;

    /**
     * 内部入账。
     *
     * @param request 入账请求
     * @return 入账结果
     */
    @PostMapping("/api/internal/wallet/credit")
    public ApiResponse<WalletCreditVO> credit(@Valid @RequestBody CreditWalletRequest request) {
        return ApiResponse.ok(toCreditVo(walletFundsService.credit(toCreditCommand(request))));
    }

    /**
     * 内部扣减。
     *
     * @param request 扣减请求
     * @return 扣减结果
     */
    @PostMapping("/api/internal/wallet/debit")
    public ApiResponse<WalletCreditVO> debit(@Valid @RequestBody CreditWalletRequest request) {
        return ApiResponse.ok(toCreditVo(walletFundsService.debit(toCreditCommand(request))));
    }

    /**
     * 内部冻结 SC。
     *
     * @param request 冻结请求
     * @return 冻结结果
     */
    @PostMapping("/api/internal/wallet/hold")
    public ApiResponse<WalletHoldVO> hold(@Valid @RequestBody HoldWalletRequest request) {
        WalletHoldDTO result = walletFundsService.hold(WalletHoldCommand.builder()
                .userId(request.getUserId())
                .amount(request.getAmount())
                .redeemOrderId(request.getRedeemOrderId())
                .build());
        return ApiResponse.ok(WalletHoldVO.builder()
                .holdId(result.getHoldId())
                .lockedScBalance(result.getLockedScBalance())
                .build());
    }

    /**
     * 内部释放 Locked SC。
     *
     * @param request 释放请求
     * @return 释放结果
     */
    @PostMapping("/api/internal/wallet/release")
    public ApiResponse<WalletReleaseVO> release(@Valid @RequestBody ReleaseWalletRequest request) {
        WalletReleaseDTO result = walletFundsService.release(WalletReleaseCommand.builder()
                .userId(request.getUserId())
                .holdId(request.getHoldId())
                .amount(request.getAmount())
                .reason(request.getReason())
                .idempotencyKey(request.getIdempotencyKey())
                .build());
        return ApiResponse.ok(WalletReleaseVO.builder()
                .scBalance(result.getScBalance())
                .lockedScBalance(result.getLockedScBalance())
                .build());
    }

    private static WalletCreditCommand toCreditCommand(CreditWalletRequest request) {
        return WalletCreditCommand.builder()
                .userId(request.getUserId())
                .currency(request.getCurrency())
                .amount(request.getAmount())
                .sourceId(request.getSourceId())
                .idempotencyKey(request.getIdempotencyKey())
                .build();
    }

    private static WalletCreditVO toCreditVo(WalletCreditDTO dto) {
        return WalletCreditVO.builder()
                .ledgerId(dto.getLedgerId())
                .balanceAfter(dto.getBalanceAfter())
                .build();
    }
}
