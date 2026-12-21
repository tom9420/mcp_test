package com.gameapi.boot.api.web;

import com.gameapi.common.ApiResponse;
import com.gameapi.user.IssuedTokenDTO;
import com.gameapi.user.UserAccountService;
import com.gameapi.user.UserCreatedDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 内部种子接口，不是公开注册 API。 */
@RestController
@RequiredArgsConstructor
public class InternalUserController {

    /** 用户账户服务。 */
    private final UserAccountService userAccountService;

    /**
     * 内部创建用户。
     *
     * @param request 创建请求
     * @return 创建结果
     */
    @PostMapping("/internal/users")
    public ApiResponse<CreatedUserVO> create(@Valid @RequestBody CreateInternalUserRequest request) {
        UserCreatedDTO created = userAccountService.createInternal(request.getLoginName(), request.getPassword());
        return ApiResponse.ok(CreatedUserVO.builder()
                .userId(created.getUserId())
                .loginName(created.getLoginName())
                .passwordSet(created.isPasswordSet())
                .build());
    }

    /**
     * 内部签发 Token。
     *
     * @param request 签发请求
     * @return Token
     */
    @PostMapping("/internal/auth/token")
    public ApiResponse<IssuedTokenVO> issue(@Valid @RequestBody IssueTokenRequest request) {
        IssuedTokenDTO issued = userAccountService.issueToken(request.getUserId(), request.getTtlSeconds());
        return ApiResponse.ok(IssuedTokenVO.builder()
                .userId(issued.getUserId())
                .token(issued.getToken())
                .build());
    }
}
