package com.gameapi.boot.api.controller;

import com.gameapi.admin.model.dto.AuthConfigSnapshotDTO;
import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.mapper.AuthConfigVoMapper;
import com.gameapi.boot.api.model.vo.AuthConfigVO;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** C 端读取登录注册配置。 */
@RestController
@RequiredArgsConstructor
public class AuthConfigController {

    private final AuthConfigService authConfigService;

    /**
     * 返回当前已发布的开关、频控与协议版本。
     *
     * @param request HTTP 请求
     * @return 配置
     */
    @GetMapping("/api/auth/config")
    public ApiResponse<AuthConfigVO> read(HttpServletRequest request) {
        AuthConfigSnapshotDTO snapshot = authConfigService.readPublished(request.getHeader(ClientHeaders.PLATFORM));
        return ApiResponse.ok(AuthConfigVoMapper.toVo(snapshot));
    }
}
