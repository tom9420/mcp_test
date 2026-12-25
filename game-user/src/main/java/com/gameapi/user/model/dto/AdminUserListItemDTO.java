package com.gameapi.user.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 后台用户列表元素。联系方式已脱敏。 */
@Getter
@Builder
public class AdminUserListItemDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 昵称，可空。 */
    private final String nickname;

    /** 注册方式。 */
    private final String registerMethod;

    /** 绑定方式。 */
    private final List<String> boundMethod;

    /** 脱敏邮箱，可空。 */
    private final String emailMasked;

    /** 脱敏手机号，可空。 */
    private final String phoneMasked;

    /** 汇总账户状态。 */
    private final String accountStatus;

    /** 当前有效限制类型。 */
    private final List<String> restrictions;

    /** 注册时间 UTC+0。 */
    private final String createdAt;
}
