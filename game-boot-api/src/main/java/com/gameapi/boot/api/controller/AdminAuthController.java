package com.gameapi.boot.api.controller;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.AdminLoginDTO;
import com.gameapi.admin.service.AdminAuthService;
import com.gameapi.boot.api.model.request.AdminLoginRequest;
import com.gameapi.boot.api.model.vo.AdminIdentityVO;
import com.gameapi.boot.api.model.vo.AdminLoginVO;
import com.gameapi.boot.api.web.AdminAuthFilter;
import com.gameapi.common.constant.RequestPaths;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 后台登录、当前身份与登出。 */
@RestController
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    /**
     * 后台密码登录。
     *
     * @param request 登录请求
     * @return JWT
     */
    @PostMapping(RequestPaths.ADMIN_LOGIN_PATH)
    public ApiResponse<AdminLoginVO> login(@Valid @RequestBody AdminLoginRequest request) {
        AdminLoginDTO issued = adminAuthService.login(request.getLoginName(), request.getPassword());
        return ApiResponse.ok(AdminLoginVO.builder()
                .operatorId(issued.getOperatorId())
                .token(issued.getToken())
                .roleCode(issued.getRoleCode())
                .build());
    }

    /**
     * 读取当前后台身份与最新权限。
     *
     * @param request HTTP 请求
     * @return 当前身份
     */
    @GetMapping("/admin/auth/me")
    public ApiResponse<AdminIdentityVO> me(HttpServletRequest request) {
        AdminIdentityDTO identity = (AdminIdentityDTO) request.getAttribute(AdminAuthFilter.IDENTITY_ATTRIBUTE);
        return ApiResponse.ok(AdminIdentityVO.builder()
                .operatorId(identity.getOperatorId())
                .loginName(identity.getLoginName())
                .roleCode(identity.getRoleCode())
                .permissions(identity.getPermissions())
                .build());
    }

    /**
     * 登出并使当前 JWT 失效。
     *
     * @param request HTTP 请求
     * @return 空成功
     */
    @PostMapping("/admin/auth/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        AdminIdentityDTO identity = (AdminIdentityDTO) request.getAttribute(AdminAuthFilter.IDENTITY_ATTRIBUTE);
        adminAuthService.logout(identity.getOperatorId());
        return ApiResponse.ok(null);
    }
}
