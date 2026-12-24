package com.gameapi.boot.api.controller;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.boot.api.model.dto.AdminWalletAdjustCommand;
import com.gameapi.boot.api.model.dto.AdminWalletAdjustResult;
import com.gameapi.boot.api.model.request.AdminWalletAdjustRequest;
import com.gameapi.boot.api.model.vo.AdminWalletAdjustVO;
import com.gameapi.boot.api.service.AdminWalletAdjustService;
import com.gameapi.boot.api.web.AdminAuthFilter;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.RequestPaths;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** 后台人工调账。 */
@RestController
@RequiredArgsConstructor
public class AdminWalletAdjustController {

    private final AdminWalletAdjustService adminWalletAdjustService;

    /**
     * 人工调账。
     *
     * @param request 调账请求
     * @param idempotencyKey 幂等键
     * @param httpRequest HTTP 请求
     * @return 调账结果
     */
    @PostMapping(RequestPaths.ADMIN_WALLET_ADJUST_PATH)
    public ApiResponse<AdminWalletAdjustVO> adjust(
            @Valid @RequestBody AdminWalletAdjustRequest request,
            @RequestHeader(value = AuthHeaders.IDEMPOTENCY_KEY, required = false) String idempotencyKey,
            HttpServletRequest httpRequest) {
        AdminWalletAdjustResult result = adminWalletAdjustService.adjust(
                identity(httpRequest),
                AdminWalletAdjustCommand.builder()
                        .userId(request.getUserId())
                        .currency(request.getCurrency())
                        .action(request.getAction())
                        .amount(request.getAmount())
                        .reason(request.getReason())
                        .holdId(request.getHoldId())
                        .idempotencyKey(idempotencyKey)
                        .build());
        return ApiResponse.ok(AdminWalletAdjustVO.builder()
                .adjustId(result.getAdjustId())
                .status(result.getStatus())
                .holdId(result.getHoldId())
                .build());
    }

    private static AdminIdentityDTO identity(HttpServletRequest httpRequest) {
        return (AdminIdentityDTO) httpRequest.getAttribute(AdminAuthFilter.IDENTITY_ATTRIBUTE);
    }
}
