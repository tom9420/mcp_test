package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.vo.UserProfileSummaryVO;
import com.gameapi.boot.api.model.vo.UserSecurityStatusVO;
import com.gameapi.boot.api.service.UserProfileApiService;
import com.gameapi.boot.api.web.CurrentUserId;
import com.gameapi.common.model.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 个人中心概要与安全状态。用户只从 Token 读取。 */
@RestController
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileApiService userProfileApiService;

    /**
     * 返回当前用户个人中心概要。
     *
     * @param userId 当前用户 ID
     * @return 概要
     */
    @GetMapping("/api/user/profile/summary")
    public ApiResponse<UserProfileSummaryVO> summary(@CurrentUserId long userId) {
        return ApiResponse.ok(userProfileApiService.summary(userId));
    }

    /**
     * 返回当前用户安全状态。
     *
     * @param userId 当前用户 ID
     * @return 安全状态
     */
    @GetMapping("/api/user/security/status")
    public ApiResponse<UserSecurityStatusVO> securityStatus(@CurrentUserId long userId) {
        return ApiResponse.ok(userProfileApiService.securityStatus(userId));
    }
}
