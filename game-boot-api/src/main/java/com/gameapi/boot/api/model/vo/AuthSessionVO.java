package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 登录态探测响应。 */
@Getter
@Builder
public class AuthSessionVO {

    /** 当前用户 ID。 */
    private final long userId;
}
