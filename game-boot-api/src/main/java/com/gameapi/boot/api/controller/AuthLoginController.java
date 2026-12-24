package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.EmailCodeLoginRequest;
import com.gameapi.boot.api.model.request.EmailPasswordLoginRequest;
import com.gameapi.boot.api.model.request.OauthLoginRequest;
import com.gameapi.boot.api.model.request.PhoneLoginRequest;
import com.gameapi.boot.api.model.vo.LoginUserInfoVO;
import com.gameapi.boot.api.model.vo.LoginVO;
import com.gameapi.boot.api.model.vo.OauthLoginVO;
import com.gameapi.boot.api.service.AuthLoginService;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.model.dto.EmailCodeLoginCommandDTO;
import com.gameapi.user.model.dto.EmailPasswordLoginCommandDTO;
import com.gameapi.user.model.dto.LoginResultDTO;
import com.gameapi.user.model.dto.LoginUserInfoDTO;
import com.gameapi.user.model.dto.OauthLoginCommandDTO;
import com.gameapi.user.model.dto.PhoneLoginCommandDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 四种公开登录接口。 */
@RestController
@RequiredArgsConstructor
public class AuthLoginController {

    private final AuthLoginService authLoginService;

    /**
     * 手机验证码登录。
     *
     * @param body 登录请求
     * @param request HTTP 请求
     * @return Token 与脱敏用户信息
     */
    @PostMapping("/api/auth/login/phone")
    public ApiResponse<LoginVO> loginPhone(@Valid @RequestBody PhoneLoginRequest body, HttpServletRequest request) {
        LoginResultDTO result = authLoginService.loginPhone(
                PhoneLoginCommandDTO.builder()
                        .phone(body.getPhone())
                        .countryCode(body.getCountryCode())
                        .verifyToken(body.getVerifyToken())
                        .build(),
                request.getHeader(ClientHeaders.PLATFORM),
                request.getHeader(ClientHeaders.DEVICE_ID));
        return ApiResponse.ok(toLoginVo(result));
    }

    /**
     * 邮箱验证码登录。
     *
     * @param body 登录请求
     * @param request HTTP 请求
     * @return Token 与脱敏用户信息
     */
    @PostMapping("/api/auth/login/email/code")
    public ApiResponse<LoginVO> loginEmailCode(
            @Valid @RequestBody EmailCodeLoginRequest body, HttpServletRequest request) {
        LoginResultDTO result = authLoginService.loginEmailCode(
                EmailCodeLoginCommandDTO.builder()
                        .email(body.getEmail())
                        .verifyToken(body.getVerifyToken())
                        .build(),
                request.getHeader(ClientHeaders.PLATFORM),
                request.getHeader(ClientHeaders.DEVICE_ID));
        return ApiResponse.ok(toLoginVo(result));
    }

    /**
     * 邮箱密码登录。
     *
     * @param body 登录请求
     * @param request HTTP 请求
     * @return Token 与脱敏用户信息
     */
    @PostMapping("/api/auth/login/email/password")
    public ApiResponse<LoginVO> loginEmailPassword(
            @Valid @RequestBody EmailPasswordLoginRequest body, HttpServletRequest request) {
        LoginResultDTO result = authLoginService.loginEmailPassword(
                EmailPasswordLoginCommandDTO.builder()
                        .email(body.getEmail())
                        .password(body.getPassword())
                        .build(),
                request.getHeader(ClientHeaders.PLATFORM),
                request.getHeader(ClientHeaders.DEVICE_ID));
        return ApiResponse.ok(toLoginVo(result));
    }

    /**
     * 第三方登录。
     *
     * @param body 登录请求
     * @param request HTTP 请求
     * @return Token、绑定状态与脱敏用户信息
     */
    @PostMapping("/api/auth/oauth/login")
    public ApiResponse<OauthLoginVO> loginOauth(
            @Valid @RequestBody OauthLoginRequest body, HttpServletRequest request) {
        LoginResultDTO result = authLoginService.loginOauth(
                OauthLoginCommandDTO.builder()
                        .provider(body.getProvider())
                        .authCode(body.getAuthCode())
                        .token(body.getToken())
                        .state(body.getState())
                        .codeVerifier(body.getCodeVerifier())
                        .build(),
                request.getHeader(ClientHeaders.PLATFORM),
                request.getHeader(ClientHeaders.DEVICE_ID));
        return ApiResponse.ok(OauthLoginVO.builder()
                .token(result.getToken())
                .bindPhoneStatus(result.getBindPhoneStatus().name())
                .userInfo(toUserInfo(result.getUserInfo()))
                .build());
    }

    private static LoginVO toLoginVo(LoginResultDTO result) {
        return LoginVO.builder()
                .token(result.getToken())
                .userInfo(toUserInfo(result.getUserInfo()))
                .build();
    }

    private static LoginUserInfoVO toUserInfo(LoginUserInfoDTO info) {
        return LoginUserInfoVO.builder()
                .userId(info.getUserId())
                .passwordSet(info.isPasswordSet())
                .phoneMasked(info.getPhoneMasked())
                .emailMasked(info.getEmailMasked())
                .build();
    }
}
