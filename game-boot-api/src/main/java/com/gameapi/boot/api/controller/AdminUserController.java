package com.gameapi.boot.api.controller;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.boot.api.model.request.AdminUserDetailRequest;
import com.gameapi.boot.api.model.request.AdminUserFreezeRequest;
import com.gameapi.boot.api.model.request.AdminUserListRequest;
import com.gameapi.boot.api.model.request.AdminUserStatusUpdateRequest;
import com.gameapi.boot.api.model.vo.AdminUserDetailVO;
import com.gameapi.boot.api.model.vo.AdminUserFreezeVO;
import com.gameapi.boot.api.model.vo.AdminUserListVO;
import com.gameapi.boot.api.model.vo.AdminUserStatusUpdatedVO;
import com.gameapi.boot.api.service.AdminUserApiService;
import com.gameapi.boot.api.service.AdminUserQueryNormalizer;
import com.gameapi.boot.api.service.AdminUserRestrictApiService;
import com.gameapi.boot.api.web.AdminAuthFilter;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 后台用户列表、详情、限制与内部冻结。 */
@RestController
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserApiService adminUserApiService;
    private final AdminUserRestrictApiService adminUserRestrictApiService;

    /**
     * 按条件分页列出用户。
     *
     * @param request 查询参数
     * @param httpRequest HTTP 请求
     * @return 列表
     */
    @GetMapping("/admin/user/list")
    public ApiResponse<AdminUserListVO> list(AdminUserListRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.ok(adminUserApiService.list(identity(httpRequest), request));
    }

    /**
     * 读取用户详情。
     *
     * @param request 查询参数
     * @param httpRequest HTTP 请求
     * @return 详情
     */
    @GetMapping("/admin/user/detail")
    public ApiResponse<AdminUserDetailVO> detail(AdminUserDetailRequest request, HttpServletRequest httpRequest) {
        long userId = AdminUserQueryNormalizer.requireUserId(request.getUserId(), request.getUid());
        return ApiResponse.ok(adminUserApiService.detail(identity(httpRequest), userId));
    }

    /**
     * 查询内部冻结明细。
     *
     * @param request 查询参数
     * @param httpRequest HTTP 请求
     * @return 冻结结果
     */
    @GetMapping("/admin/user/internal-freeze")
    public ApiResponse<AdminUserFreezeVO> freeze(AdminUserFreezeRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.ok(adminUserRestrictApiService.freeze(identity(httpRequest), request));
    }

    /**
     * 施加或解除账号限制。
     *
     * @param request 更新请求
     * @param httpRequest HTTP 请求
     * @return 更新结果
     */
    @PostMapping("/admin/user/status/update")
    public ApiResponse<AdminUserStatusUpdatedVO> updateStatus(
            @Valid @RequestBody AdminUserStatusUpdateRequest request, HttpServletRequest httpRequest) {
        return ApiResponse.ok(adminUserRestrictApiService.updateStatus(identity(httpRequest), request));
    }

    private static AdminIdentityDTO identity(HttpServletRequest request) {
        return (AdminIdentityDTO) request.getAttribute(AdminAuthFilter.IDENTITY_ATTRIBUTE);
    }
}
