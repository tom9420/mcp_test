package com.gameapi.user.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 个人中心安全状态。联系方式已脱敏。 */
@Getter
@Builder
public class UserSecurityStatusDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 注册方式。 */
    private final String registerMethod;

    /** 当前已绑定方式。 */
    private final List<String> boundMethod;

    /** 脱敏邮箱，可空。 */
    private final String emailMasked;

    /** 脱敏手机号，可空。 */
    private final String phoneMasked;

    /** 是否已设置密码。 */
    private final boolean passwordSet;

    /** 最近改密时间，UTC+0 ISO-8601，未设密码时为空。 */
    private final String lastPasswordUpdate;
}
