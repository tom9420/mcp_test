package com.gameapi.boot.api.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gameapi.user.model.dto.AdminUserRestrictionViewDTO;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 后台用户详情。无冻结权限时省略内部冻结字段。 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdminUserDetailVO {

    /** 资料。 */
    private final AdminUserProfileVO profile;

    /** 安全摘要。 */
    private final AdminUserSecurityVO security;

    /** 可用余额，未开户时为空。 */
    private final AdminUserWalletVO wallet;

    /** KYC 只读占位。 */
    private final AdminUserKycVO kyc;

    /** VIP 只读占位。 */
    private final int vipLevel;

    /** 当前有效限制。 */
    private final List<AdminUserRestrictionViewDTO> restrictions;

    /** 当前 SC frozen 合计，仅有权限时出现。 */
    private final String internalFreeze;

    /** 游戏记录占位。 */
    private final List<String> records;

    /** 备注占位。 */
    private final List<String> notes;
}
