package com.gameapi.boot.api.mapper;

import com.gameapi.admin.model.dto.AuthConfigSnapshotDTO;
import com.gameapi.boot.api.model.vo.AuthChannelLimitsVO;
import com.gameapi.boot.api.model.vo.AuthConfigVO;
import com.gameapi.boot.api.model.vo.AuthFixedRulesVO;
import com.gameapi.boot.api.model.vo.AuthLimitsVO;
import com.gameapi.boot.api.model.vo.AuthMethodsVO;

/** 将配置快照映射为 C 端响应。 */
public final class AuthConfigVoMapper {

    private AuthConfigVoMapper() {
        // 禁止实例化。
    }

    /**
     * 组装 C 端配置响应。
     *
     * @param snapshot 已发布快照
     * @return 响应对象
     */
    public static AuthConfigVO toVo(AuthConfigSnapshotDTO snapshot) {
        return AuthConfigVO.builder()
                .configVersion(snapshot.getConfigVersion())
                .authMethods(methods(snapshot))
                .limits(limits(snapshot))
                .agreementVersion(snapshot.getAgreementVersion())
                .fixedRules(fixedRules(snapshot))
                .build();
    }

    private static AuthMethodsVO methods(AuthConfigSnapshotDTO snapshot) {
        return AuthMethodsVO.builder()
                .phoneRegister(snapshot.isPhoneRegister())
                .phoneLogin(snapshot.isPhoneLogin())
                .emailRegister(snapshot.isEmailRegister())
                .emailCodeLogin(snapshot.isEmailCodeLogin())
                .emailPasswordLogin(snapshot.isEmailPasswordLogin())
                .googleLogin(snapshot.isGoogleLogin())
                .facebookLogin(snapshot.isFacebookLogin())
                .xLogin(snapshot.isXLogin())
                .tiktokLogin(snapshot.isTiktokLogin())
                .appleLogin(snapshot.isAppleLogin())
                .build();
    }

    private static AuthLimitsVO limits(AuthConfigSnapshotDTO snapshot) {
        return AuthLimitsVO.builder()
                .sms(AuthChannelLimitsVO.builder()
                        .accountHourly(snapshot.getSmsAccountHourly())
                        .accountDaily(snapshot.getSmsAccountDaily())
                        .ipHourly(snapshot.getSmsIpHourly())
                        .deviceHourly(snapshot.getSmsDeviceHourly())
                        .cooldownSeconds(snapshot.getSmsCooldownSeconds())
                        .ttlSeconds(snapshot.getSmsTtlSeconds())
                        .dailyFullNoAutoIncrease(snapshot.isSmsDailyFullNoAutoIncrease())
                        .build())
                .email(AuthChannelLimitsVO.builder()
                        .accountHourly(snapshot.getEmailAccountHourly())
                        .accountDaily(snapshot.getEmailAccountDaily())
                        .ipHourly(snapshot.getEmailIpHourly())
                        .deviceHourly(snapshot.getEmailDeviceHourly())
                        .cooldownSeconds(snapshot.getEmailCooldownSeconds())
                        .ttlSeconds(snapshot.getEmailTtlSeconds())
                        .dailyFullNoAutoIncrease(snapshot.isEmailDailyFullNoAutoIncrease())
                        .build())
                .build();
    }

    private static AuthFixedRulesVO fixedRules(AuthConfigSnapshotDTO snapshot) {
        return AuthFixedRulesVO.builder()
                .phoneRegisterNoPassword(snapshot.isPhoneRegisterNoPassword())
                .emailRegisterPasswordOptional(snapshot.isEmailRegisterPasswordOptional())
                .phoneLoginNoAutoRegister(snapshot.isPhoneLoginNoAutoRegister())
                .passwordMinLength(snapshot.getPasswordMinLength())
                .passwordMaxLength(snapshot.getPasswordMaxLength())
                .passwordRequireLetterAndDigit(snapshot.isPasswordRequireLetterAndDigit())
                .passwordFailLockCount(snapshot.getPasswordFailLockCount())
                .passwordFailLockMinutes(snapshot.getPasswordFailLockMinutes())
                .passwordDailyUnlockCycles(snapshot.getPasswordDailyUnlockCycles())
                .passwordLockDoesNotAffectCodeLogin(snapshot.isPasswordLockDoesNotAffectCodeLogin())
                .codeFailInvalidateCount(snapshot.getCodeFailInvalidateCount())
                .registerMustAcceptAgreement(snapshot.isRegisterMustAcceptAgreement())
                .build();
    }
}
