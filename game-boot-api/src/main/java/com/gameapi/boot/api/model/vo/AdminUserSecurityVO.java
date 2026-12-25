package com.gameapi.boot.api.model.vo;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 后台用户详情安全块。联系方式已脱敏。 */
@Getter
@Builder
public class AdminUserSecurityVO {

    /** 绑定方式。 */
    private final List<String> boundMethod;

    /** 脱敏邮箱，可空。 */
    private final String emailMasked;

    /** 脱敏手机号，可空。 */
    private final String phoneMasked;

    /** 手机号绑定状态。 */
    private final String phoneStatus;

    /** 是否已设密码。 */
    private final boolean passwordSet;

    /** 最近改密时间，可空。 */
    private final String lastPasswordUpdate;
}
