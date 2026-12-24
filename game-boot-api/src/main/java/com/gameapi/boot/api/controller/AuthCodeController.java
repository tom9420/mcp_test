package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.AuthCodeSendRequest;
import com.gameapi.boot.api.model.request.AuthCodeVerifyRequest;
import com.gameapi.boot.api.model.vo.AuthCodeSendVO;
import com.gameapi.boot.api.model.vo.AuthCodeVerifyVO;
import com.gameapi.boot.api.web.BearerTokenResolver;
import com.gameapi.boot.api.web.ClientIpResolver;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.VerifyCodeSendCommandDTO;
import com.gameapi.user.model.dto.VerifyCodeSendResultDTO;
import com.gameapi.user.model.dto.VerifyCodeVerifyCommandDTO;
import com.gameapi.user.model.dto.VerifyCodeVerifyResultDTO;
import com.gameapi.user.service.EmailPasswordSetService;
import com.gameapi.user.service.VerifyCodeNormalizer;
import com.gameapi.user.service.VerifyCodeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 验证码发送与校验。 */
@RestController
@RequiredArgsConstructor
public class AuthCodeController {

    private final VerifyCodeService verifyCodeService;
    private final BearerTokenResolver bearerTokenResolver;
    private final ClientIpResolver clientIpResolver;
    private final EmailPasswordSetService emailPasswordSetService;

    /**
     * 发送短信或邮箱验证码。
     *
     * @param body 发码请求
     * @param request HTTP 请求
     * @return 请求号与冷却秒
     */
    @PostMapping("/api/auth/code/send")
    public ApiResponse<AuthCodeSendVO> send(@Valid @RequestBody AuthCodeSendRequest body, HttpServletRequest request) {
        VerifyCodeScene scene = VerifyCodeNormalizer.requireScene(body.getScene());
        long userId = scene.loginRequired() ? bearerTokenResolver.requireUserId(request) : 0L;
        requirePasswordSetTarget(scene, userId, body.getTarget(), body.getCountryCode());
        VerifyCodeSendResultDTO result = verifyCodeService.send(VerifyCodeSendCommandDTO.builder()
                .scene(body.getScene())
                .target(body.getTarget())
                .countryCode(body.getCountryCode())
                .deviceId(request.getHeader(ClientHeaders.DEVICE_ID))
                .clientIp(clientIpResolver.resolve(request))
                .platform(request.getHeader(ClientHeaders.PLATFORM))
                .userId(userId)
                .build());
        return ApiResponse.ok(AuthCodeSendVO.builder()
                .codeRequestId(result.getCodeRequestId())
                .cooldownSeconds(result.getCooldownSeconds())
                .build());
    }

    /**
     * 校验验证码并返回 verifyToken。
     *
     * @param body 校验请求
     * @param request HTTP 请求
     * @return 校验令牌
     */
    @PostMapping("/api/auth/code/verify")
    public ApiResponse<AuthCodeVerifyVO> verify(
            @Valid @RequestBody AuthCodeVerifyRequest body, HttpServletRequest request) {
        VerifyCodeVerifyResultDTO result = verifyCodeService.verify(VerifyCodeVerifyCommandDTO.builder()
                .scene(body.getScene())
                .target(body.getTarget())
                .countryCode(body.getCountryCode())
                .code(body.getCode())
                .codeRequestId(body.getCodeRequestId())
                .platform(request.getHeader(ClientHeaders.PLATFORM))
                .build());
        return ApiResponse.ok(
                AuthCodeVerifyVO.builder().verifyToken(result.getVerifyToken()).build());
    }

    private void requirePasswordSetTarget(VerifyCodeScene scene, long userId, String target, String countryCode) {
        if (scene != VerifyCodeScene.EMAIL_PASSWORD_SET) {
            return;
        }
        String email = VerifyCodeNormalizer.requireTarget(scene, target, countryCode);
        emailPasswordSetService.requirePasswordSetTarget(userId, email);
    }
}
