package com.gameapi.boot.api.model.vo;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 个人中心概要。不含锁定 SC、内部冻结和密码材料。 */
@Getter
@Builder
public class UserProfileSummaryVO {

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

    /** 只读 KYC 状态。 */
    private final String kycStatus;

    /** 是否已设置密码。 */
    private final boolean passwordSet;

    /** 只读 VIP 等级。 */
    private final int vipLevel;

    /** 可用 GC。 */
    private final String gcBalance;

    /** 可用 SC。 */
    private final String scBalance;

    /** 账户状态名。 */
    private final String accountStatus;
}
