package com.gameapi.boot.api.controller;

import com.gameapi.admin.enums.WalletConfigKey;
import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.WalletConfigRecord;
import com.gameapi.admin.model.dto.WalletConfigSavedDTO;
import com.gameapi.admin.service.WalletConfigService;
import com.gameapi.boot.api.model.request.AdminWalletConfigSaveRequest;
import com.gameapi.boot.api.model.vo.AdminWalletConfigItemVO;
import com.gameapi.boot.api.model.vo.AdminWalletConfigSavedVO;
import com.gameapi.boot.api.model.vo.AdminWalletConfigVO;
import com.gameapi.boot.api.web.AdminAuthFilter;
import com.gameapi.common.constant.RequestPaths;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 后台钱包配置读取与发布。 */
@RestController
@RequiredArgsConstructor
public class AdminWalletConfigController {

    private final WalletConfigService walletConfigService;

    /**
     * 读取钱包配置。
     *
     * @param httpRequest HTTP 请求
     * @return 配置
     */
    @GetMapping(RequestPaths.ADMIN_WALLET_CONFIG_PATH)
    public ApiResponse<AdminWalletConfigVO> readConfig(HttpServletRequest httpRequest) {
        List<WalletConfigRecord> rows = walletConfigService.read(identity(httpRequest));
        return ApiResponse.ok(toConfigVo(rows));
    }

    /**
     * 发布钱包配置。
     *
     * @param request 发布请求
     * @param httpRequest HTTP 请求
     * @return 发布结果
     */
    @PostMapping(RequestPaths.ADMIN_WALLET_CONFIG_PATH)
    public ApiResponse<AdminWalletConfigSavedVO> saveConfig(
            @Valid @RequestBody AdminWalletConfigSaveRequest request, HttpServletRequest httpRequest) {
        WalletConfigSavedDTO saved = walletConfigService.save(
                identity(httpRequest), request.getConfigKey(), request.getValue(), request.getReason());
        return ApiResponse.ok(AdminWalletConfigSavedVO.builder()
                .publishResult(saved.isPublishResult())
                .configKey(saved.getConfigKey())
                .value(saved.getValue())
                .configVersion(saved.getConfigVersion())
                .build());
    }

    private static AdminIdentityDTO identity(HttpServletRequest httpRequest) {
        return (AdminIdentityDTO) httpRequest.getAttribute(AdminAuthFilter.IDENTITY_ATTRIBUTE);
    }

    private static AdminWalletConfigVO toConfigVo(List<WalletConfigRecord> rows) {
        List<AdminWalletConfigItemVO> items = new ArrayList<>();
        int version = 1;
        for (WalletConfigRecord row : rows) {
            items.add(AdminWalletConfigItemVO.builder()
                    .configKey(row.getConfigKey())
                    .value(row.getConfigValue())
                    .valueType(row.getValueType())
                    .readonly(row.isReadonly())
                    .configVersion(row.getConfigVersion())
                    .build());
            if (WalletConfigKey.CONFIG_VERSION.key().equals(row.getConfigKey())) {
                version = Integer.parseInt(row.getConfigValue());
            }
        }
        return AdminWalletConfigVO.builder()
                .items(List.copyOf(items))
                .configVersion(version)
                .build();
    }
}
