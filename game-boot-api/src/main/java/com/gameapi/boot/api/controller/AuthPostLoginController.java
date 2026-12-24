package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.vo.PostLoginCheckVO;
import com.gameapi.boot.api.web.CurrentUserId;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.model.dto.PostLoginCheckResultDTO;
import com.gameapi.user.service.PostLoginCheckService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 登录后弹窗判断。 */
@RestController
@RequiredArgsConstructor
public class AuthPostLoginController {

    private final PostLoginCheckService postLoginCheckService;

    /**
     * 判断当前账号登录后是否弹绑手机。第一批固定不弹 KYC。
     *
     * @param userId 当前用户
     * @param entrySource 入口来源
     * @return 弹窗结果
     */
    @GetMapping("/api/auth/post-login/check")
    public ApiResponse<PostLoginCheckVO> check(
            @CurrentUserId long userId, @RequestParam(value = "entrySource", required = false) String entrySource) {
        PostLoginCheckResultDTO result = postLoginCheckService.check(userId, entrySource);
        return ApiResponse.ok(PostLoginCheckVO.builder()
                .kycPopup(result.isKycPopup())
                .kycUrl(result.getKycUrl())
                .bindPhonePrompt(result.isBindPhonePrompt())
                .bindRequiredLevel(result.getBindRequiredLevel().name())
                .build());
    }
}
