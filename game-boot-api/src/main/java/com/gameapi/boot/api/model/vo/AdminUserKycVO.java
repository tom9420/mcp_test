package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 后台用户详情 KYC 只读占位。 */
@Getter
@Builder
public class AdminUserKycVO {

    /** KYC 状态。 */
    private final String kycStatus;
}
