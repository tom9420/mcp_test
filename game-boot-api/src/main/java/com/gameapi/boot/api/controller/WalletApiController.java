package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.OpenWalletRequest;
import com.gameapi.boot.api.model.request.SwitchCurrencyRequest;
import com.gameapi.boot.api.web.CurrentUserId;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.wallet.model.dto.WalletSummaryDTO;
import com.gameapi.wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 钱包摘要、币种切换与内部开户。 */
@RestController
@RequiredArgsConstructor
public class WalletApiController {

    private final WalletService walletService;

    /**
     * 内部开通钱包。
     *
     * @param request 开户请求
     * @return 钱包摘要
     */
    @PostMapping("/internal/wallet/open")
    public ApiResponse<WalletSummaryDTO> open(@Valid @RequestBody OpenWalletRequest request) {
        return ApiResponse.ok(walletService.openInternal(request.getUserId()));
    }

    /**
     * 查询当前用户钱包摘要。
     *
     * @param userId 当前用户 ID
     * @return 钱包摘要
     */
    @GetMapping("/api/wallet/summary")
    public ApiResponse<WalletSummaryDTO> summary(@CurrentUserId long userId) {
        return ApiResponse.ok(walletService.summary(userId));
    }

    /**
     * 切换当前用户展示币种。
     *
     * @param userId 当前用户 ID
     * @param request 切币种请求
     * @return 钱包摘要
     */
    @PostMapping("/api/wallet/switch-currency")
    public ApiResponse<WalletSummaryDTO> switchCurrency(
            @CurrentUserId long userId, @Valid @RequestBody SwitchCurrencyRequest request) {
        return ApiResponse.ok(walletService.switchCurrency(userId, request.getCurrency()));
    }
}
