package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.PhoneBindRequest;
import com.gameapi.boot.api.model.vo.PhoneBindVO;
import com.gameapi.boot.api.web.CurrentUserId;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.model.dto.PhoneBindCommandDTO;
import com.gameapi.user.model.dto.PhoneBindResultDTO;
import com.gameapi.user.service.PhoneBindService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 已登录用户绑定手机号。 */
@RestController
@RequiredArgsConstructor
public class AuthPhoneBindController {

    private final PhoneBindService phoneBindService;

    /**
     * 绑定手机号。
     *
     * @param userId 当前用户
     * @param body 绑定请求
     * @return 绑定状态与回跳地址
     */
    @PostMapping("/api/auth/phone/bind")
    public ApiResponse<PhoneBindVO> bind(@CurrentUserId long userId, @Valid @RequestBody PhoneBindRequest body) {
        PhoneBindResultDTO result = phoneBindService.bind(PhoneBindCommandDTO.builder()
                .userId(userId)
                .phone(body.getPhone())
                .countryCode(body.getCountryCode())
                .verifyToken(body.getVerifyToken())
                .returnUrl(body.getReturnUrl())
                .build());
        return ApiResponse.ok(PhoneBindVO.builder()
                .bindPhoneStatus(result.getBindPhoneStatus().name())
                .returnUrl(result.getReturnUrl())
                .build());
    }
}
