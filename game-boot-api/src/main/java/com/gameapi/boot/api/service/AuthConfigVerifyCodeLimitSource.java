package com.gameapi.boot.api.service;

import com.gameapi.admin.model.dto.AuthConfigSnapshotDTO;
import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.user.model.dto.VerifyCodeLimitSnapshotDTO;
import com.gameapi.user.service.VerifyCodeLimitSource;
import lombok.RequiredArgsConstructor;

/** 从已发布登录注册配置读取验证码频控。 */
@RequiredArgsConstructor
public class AuthConfigVerifyCodeLimitSource implements VerifyCodeLimitSource {

    private final AuthConfigService authConfigService;

    @Override
    public VerifyCodeLimitSnapshotDTO current(String platform) {
        AuthConfigSnapshotDTO snapshot = authConfigService.readPublished(platform);
        return VerifyCodeLimitSnapshotDTO.builder()
                .phoneRegister(snapshot.isPhoneRegister())
                .phoneLogin(snapshot.isPhoneLogin())
                .emailRegister(snapshot.isEmailRegister())
                .emailCodeLogin(snapshot.isEmailCodeLogin())
                .smsAccountHourly(snapshot.getSmsAccountHourly())
                .smsAccountDaily(snapshot.getSmsAccountDaily())
                .smsIpHourly(snapshot.getSmsIpHourly())
                .smsDeviceHourly(snapshot.getSmsDeviceHourly())
                .smsCooldownSeconds(snapshot.getSmsCooldownSeconds())
                .smsTtlSeconds(snapshot.getSmsTtlSeconds())
                .smsDailyFullNoAutoIncrease(snapshot.isSmsDailyFullNoAutoIncrease())
                .emailAccountHourly(snapshot.getEmailAccountHourly())
                .emailAccountDaily(snapshot.getEmailAccountDaily())
                .emailIpHourly(snapshot.getEmailIpHourly())
                .emailDeviceHourly(snapshot.getEmailDeviceHourly())
                .emailCooldownSeconds(snapshot.getEmailCooldownSeconds())
                .emailTtlSeconds(snapshot.getEmailTtlSeconds())
                .emailDailyFullNoAutoIncrease(snapshot.isEmailDailyFullNoAutoIncrease())
                .codeFailInvalidateCount(snapshot.getCodeFailInvalidateCount())
                .build();
    }
}
