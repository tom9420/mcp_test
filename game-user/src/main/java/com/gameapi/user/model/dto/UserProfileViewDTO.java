package com.gameapi.user.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 个人中心资料与安全摘要，不含钱包余额。 */
@Getter
@Builder
public class UserProfileViewDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 昵称，可空。 */
    private final String nickname;

    /** 头像地址，可空。 */
    private final String avatarUrl;

    /** 注册方式。 */
    private final String registerMethod;

    /** 当前已绑定方式。 */
    private final List<String> boundMethod;

    /** 脱敏邮箱，可空。 */
    private final String emailMasked;

    /** 脱敏手机号，可空。 */
    private final String phoneMasked;

    /** 手机号绑定状态。 */
    private final String phoneStatus;

    /** 是否已设置密码。 */
    private final boolean passwordSet;

    /** 账户状态名。 */
    private final String accountStatus;
}
