package com.gameapi.boot.api.model.request;

import lombok.Getter;
import lombok.Setter;

/** 后台用户详情查询参数。 */
@Getter
@Setter
public class AdminUserDetailRequest {

    /** 用户 ID。 */
    private Long userId;

    /** 原文 uid。 */
    private Long uid;
}
