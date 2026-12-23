package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.EmailRegisterRequest;
import com.gameapi.boot.api.model.request.PhoneRegisterRequest;
import com.gameapi.boot.api.model.vo.EmailRegisterVO;
import com.gameapi.boot.api.model.vo.PhoneRegisterVO;
import com.gameapi.boot.api.service.AuthRegisterService;
import com.gameapi.boot.api.web.ClientIpResolver;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.model.dto.EmailRegisterCommandDTO;
import com.gameapi.user.model.dto.PhoneRegisterCommandDTO;
import com.gameapi.user.model.dto.RegisterResultDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 手机号注册与邮箱验证码注册。 */
@RestController
@RequiredArgsConstructor
public class AuthRegisterController {

    private final AuthRegisterService authRegisterService;
    private final ClientIpResolver clientIpResolver;

    /**
     * 手机号注册。不接收密码。
     *
     * @param body 注册请求
     * @param request HTTP 请求
     * @return Token 与用户 ID
     */
    @PostMapping("/api/auth/register/phone")
    public ApiResponse<PhoneRegisterVO> registerPhone(
            @Valid @RequestBody PhoneRegisterRequest body, HttpServletRequest request) {
        RegisterResultDTO result = authRegisterService.registerPhone(
                PhoneRegisterCommandDTO.builder()
                        .phone(body.getPhone())
                        .countryCode(body.getCountryCode())
                        .verifyToken(body.getVerifyToken())
                        .agreementAccepted(body.getAgreementAccepted())
                        .agreementVersion(body.getAgreementVersion())
                        .password(body.getPassword())
                        .registerIp(clientIpResolver.resolve(request))
                        .build(),
                request.getHeader(ClientHeaders.PLATFORM));
        return ApiResponse.ok(PhoneRegisterVO.builder()
                .token(result.getToken())
                .userId(result.getUserId())
                .build());
    }

    /**
     * 邮箱验证码注册。不接收密码。
     *
     * @param body 注册请求
     * @param request HTTP 请求
     * @return Token、用户 ID 与 passwordSet
     */
    @PostMapping("/api/auth/register/email")
    public ApiResponse<EmailRegisterVO> registerEmail(
            @Valid @RequestBody EmailRegisterRequest body, HttpServletRequest request) {
        RegisterResultDTO result = authRegisterService.registerEmail(
                EmailRegisterCommandDTO.builder()
                        .email(body.getEmail())
                        .verifyToken(body.getVerifyToken())
                        .agreementAccepted(body.getAgreementAccepted())
                        .agreementVersion(body.getAgreementVersion())
                        .password(body.getPassword())
                        .registerIp(clientIpResolver.resolve(request))
                        .build(),
                request.getHeader(ClientHeaders.PLATFORM));
        return ApiResponse.ok(EmailRegisterVO.builder()
                .token(result.getToken())
                .userId(result.getUserId())
                .passwordSet(result.isPasswordSet())
                .build());
    }
}
