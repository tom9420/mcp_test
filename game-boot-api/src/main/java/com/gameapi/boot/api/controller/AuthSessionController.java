package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.vo.AuthSessionVO;
import com.gameapi.boot.api.web.CurrentUserId;
import com.gameapi.common.model.dto.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 需要登录的探测接口，用于验收 Token 校验。 */
@RestController
public class AuthSessionController {

    /**
     * 返回当前登录用户。
     *
     * @param userId 当前用户 ID
     * @return 登录态
     */
    @GetMapping("/api/auth/session")
    public ApiResponse<AuthSessionVO> session(@CurrentUserId long userId) {
        return ApiResponse.ok(AuthSessionVO.builder().userId(userId).build());
    }
}
