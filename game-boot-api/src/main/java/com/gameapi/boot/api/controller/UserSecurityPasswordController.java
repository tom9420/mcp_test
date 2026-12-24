package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.ProfilePasswordSetRequest;
import com.gameapi.boot.api.model.vo.ProfilePasswordSetVO;
import com.gameapi.boot.api.service.AuthPasswordService;
import com.gameapi.boot.api.web.BearerTokenResolver;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.model.dto.PasswordSetResultDTO;
import com.gameapi.user.model.dto.ProfilePasswordSetCommandDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 个人中心设置密码。 */
@RestController
@RequiredArgsConstructor
public class UserSecurityPasswordController {

    private final AuthPasswordService authPasswordService;
    private final BearerTokenResolver bearerTokenResolver;

    /**
     * 个人中心设置密码。
     *
     * @param body 设密请求
     * @param request HTTP 请求
     * @return 成功标记与是否已设置密码
     */
    @PostMapping("/api/user/security/password/set")
    public ApiResponse<ProfilePasswordSetVO> setProfilePassword(
            @Valid @RequestBody ProfilePasswordSetRequest body, HttpServletRequest request) {
        long userId = bearerTokenResolver.requireUserId(request);
        PasswordSetResultDTO result = authPasswordService.applyByEmailCode(
                ProfilePasswordSetCommandDTO.builder()
                        .userId(userId)
                        .emailCode(body.getEmailCode())
                        .newPassword(body.getNewPassword())
                        .confirmPassword(body.getConfirmPassword())
                        .build(),
                request.getHeader(ClientHeaders.PLATFORM));
        return ApiResponse.ok(ProfilePasswordSetVO.builder()
                .success(true)
                .passwordSet(result.isPasswordSet())
                .build());
    }
}
