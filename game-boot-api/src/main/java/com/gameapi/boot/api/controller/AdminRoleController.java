package com.gameapi.boot.api.controller;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.AdminRoleSavedDTO;
import com.gameapi.admin.service.AdminRoleService;
import com.gameapi.boot.api.model.request.AdminRoleSaveRequest;
import com.gameapi.boot.api.model.vo.AdminRoleSavedVO;
import com.gameapi.boot.api.web.AdminAuthFilter;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 后台角色权限保存。 */
@RestController
@RequiredArgsConstructor
public class AdminRoleController {

    private final AdminRoleService adminRoleService;

    /**
     * 保存已有角色权限。
     *
     * @param request 保存请求
     * @param httpRequest HTTP 请求
     * @return 角色 ID
     */
    @PostMapping("/admin/permission/role/save")
    public ApiResponse<AdminRoleSavedVO> save(
            @Valid @RequestBody AdminRoleSaveRequest request, HttpServletRequest httpRequest) {
        AdminIdentityDTO identity = (AdminIdentityDTO) httpRequest.getAttribute(AdminAuthFilter.IDENTITY_ATTRIBUTE);
        AdminRoleSavedDTO saved = adminRoleService.savePermissions(
                identity, request.getRoleCode(), request.getPermissions(), request.getReason());
        return ApiResponse.ok(
                AdminRoleSavedVO.builder().roleId(saved.getRoleId()).build());
    }
}
