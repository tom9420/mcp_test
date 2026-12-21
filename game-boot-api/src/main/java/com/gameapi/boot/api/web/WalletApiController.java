package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiFields;
import com.gameapi.common.ApiMessages;
import com.gameapi.common.ApiResponse;
import com.gameapi.common.AuthHeaders;
import com.gameapi.common.HttpStatuses;
import com.gameapi.user.UserAccountService;
import com.gameapi.wallet.WalletService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Wallet summary, currency switch, and internal open-account.
 */
@RestController
public class WalletApiController {

    private final WalletService walletService;
    private final UserAccountService userAccountService;

    public WalletApiController(WalletService walletService, UserAccountService userAccountService) {
        this.walletService = walletService;
        this.userAccountService = userAccountService;
    }

    @PostMapping("/internal/wallet/open")
    public ApiResponse<Map<String, Object>> open(@RequestBody Map<String, Object> body) {
        long userId = InternalRequestValues.requireUserId(body.get(ApiFields.USER_ID));
        return ApiResponse.ok(walletService.openInternal(userId));
    }

    @GetMapping("/api/wallet/summary")
    public ApiResponse<Map<String, Object>> summary(HttpServletRequest request) {
        return ApiResponse.ok(walletService.summary(requireUser(request)));
    }

    @PostMapping("/api/wallet/switch-currency")
    public ApiResponse<Map<String, Object>> switchCurrency(
            HttpServletRequest request, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(walletService.switchCurrency(requireUser(request), body.get(ApiFields.CURRENCY)));
    }

    private long requireUser(HttpServletRequest request) {
        String header = request.getHeader(AuthHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(AuthHeaders.BEARER_PREFIX)) {
            throw new ApiException(ApiCodes.UNAUTHORIZED, ApiMessages.MISSING_TOKEN, HttpStatuses.UNAUTHORIZED);
        }
        return userAccountService.validateToken(header.substring(AuthHeaders.BEARER_PREFIX.length()).trim());
    }
}
