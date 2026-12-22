package com.gameapi.boot.api.model.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** 内部签发 Token 请求。 */
@Getter
@Setter
public class IssueTokenRequest {

    /** Token 有效秒数上限。 */
    public static final long MAX_TTL_SECONDS = 86400L;

    /** 用户 ID。 */
    @NotNull
    @Positive
    private Long userId;

    /** 有效秒数，空则使用默认值。 */
    @Min(1)
    @Max(MAX_TTL_SECONDS)
    private Long ttlSeconds;
}
