package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 后台用户详情资料块。 */
@Getter
@Builder
public class AdminUserProfileVO {

    /** 用户 ID。 */
    private final long userId;

    /** 昵称，可空。 */
    private final String nickname;

    /** 头像，可空。 */
    private final String avatarUrl;

    /** 注册方式。 */
    private final String registerMethod;

    /** 注册时间 UTC+0。 */
    private final String createdAt;

    /** 汇总账户状态。 */
    private final String accountStatus;
}
