package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.EmailPasswordSetRequest;
import com.gameapi.boot.api.model.vo.EmailPasswordSetVO;
import com.gameapi.boot.api.service.AuthPasswordService;
import com.gameapi.boot.api.web.BearerTokenResolver;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.enums.EmailPasswordSource;
import com.gameapi.user.model.dto.EmailPasswordSetCommandDTO;
import com.gameapi.user.model.dto.PasswordSetResultDTO;
import com.gameapi.user.service.PasswordSetFaults;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 设置或找回邮箱密码。 */
@RestController
@RequiredArgsConstructor
public class AuthPasswordController {

    private final AuthPasswordService authPasswordService;
    private final BearerTokenResolver bearerTokenResolver;

    /**
     * 设置或找回邮箱密码。
     *
     * @param body 设密请求
     * @param request HTTP 请求
     * @return 是否已设置密码与找回结果
     */
    @PostMapping("/api/auth/password/email/set")
    public ApiResponse<EmailPasswordSetVO> setEmailPassword(
            @Valid @RequestBody EmailPasswordSetRequest body, HttpServletRequest request) {
        EmailPasswordSource source = EmailPasswordSource.fromRaw(body.getSource());
        if (source == null) {
            throw PasswordSetFaults.sourceInvalid();
        }
        long userId = source == EmailPasswordSource.PROFILE ? bearerTokenResolver.requireUserId(request) : 0L;
        PasswordSetResultDTO result = authPasswordService.applyByToken(
                EmailPasswordSetCommandDTO.builder()
                        .email(body.getEmail())
                        .verifyToken(body.getVerifyToken())
                        .newPassword(body.getNewPassword())
                        .confirmPassword(body.getConfirmPassword())
                        .source(body.getSource())
                        .userId(userId)
                        .build(),
                request.getHeader(ClientHeaders.PLATFORM));
        return ApiResponse.ok(EmailPasswordSetVO.builder()
                .passwordSet(result.isPasswordSet())
                .resetResult(result.isResetResult())
                .build());
    }
}
