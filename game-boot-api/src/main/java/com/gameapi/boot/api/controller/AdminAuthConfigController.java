package com.gameapi.boot.api.controller;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.AuthConfigSavedDTO;
import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.model.request.AdminAuthConfigSaveRequest;
import com.gameapi.boot.api.model.vo.AdminAuthConfigSavedVO;
import com.gameapi.boot.api.web.AdminAuthFilter;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 后台发布登录注册配置。 */
@RestController
@RequiredArgsConstructor
public class AdminAuthConfigController {

    private final AuthConfigService authConfigService;

    /**
     * 发布一个可写配置键。
     *
     * @param request 保存请求
     * @param httpRequest HTTP 请求
     * @return 发布结果
     */
    @PostMapping("/admin/auth/config/save")
    public ApiResponse<AdminAuthConfigSavedVO> save(
            @Valid @RequestBody AdminAuthConfigSaveRequest request, HttpServletRequest httpRequest) {
        AdminIdentityDTO identity = (AdminIdentityDTO) httpRequest.getAttribute(AdminAuthFilter.IDENTITY_ATTRIBUTE);
        AuthConfigSavedDTO saved =
                authConfigService.save(identity, request.getConfigKey(), request.getValue(), request.getReason());
        return ApiResponse.ok(AdminAuthConfigSavedVO.builder()
                .result(saved.isResult())
                .configKey(saved.getConfigKey())
                .value(saved.getValue())
                .configVersion(saved.getConfigVersion())
                .build());
    }
}
