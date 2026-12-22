package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.model.request.CreateInternalUserRequest;
import com.gameapi.boot.api.model.request.IssueTokenRequest;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.model.dto.IssuedTokenDTO;
import com.gameapi.user.model.dto.UserCreatedDTO;
import com.gameapi.user.service.UserAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 内部种子接口，不是公开注册 API。 */
@RestController
@RequiredArgsConstructor
public class InternalUserController {

    private final UserAccountService userAccountService;

    /**
     * 内部创建用户。
     *
     * @param request 创建请求
     * @return 创建结果
     */
    @PostMapping("/internal/users")
    public ApiResponse<UserCreatedDTO> create(@Valid @RequestBody CreateInternalUserRequest request) {
        return ApiResponse.ok(userAccountService.createInternal(request.getLoginName(), request.getPassword()));
    }

    /**
     * 内部签发 Token。
     *
     * @param request 签发请求
     * @return Token
     */
    @PostMapping("/internal/auth/token")
    public ApiResponse<IssuedTokenDTO> issue(@Valid @RequestBody IssueTokenRequest request) {
        return ApiResponse.ok(userAccountService.issueToken(request.getUserId(), request.getTtlSeconds()));
    }
}
