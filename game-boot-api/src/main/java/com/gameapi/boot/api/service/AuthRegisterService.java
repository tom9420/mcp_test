package com.gameapi.boot.api.service;

import com.gameapi.admin.model.dto.AuthConfigSnapshotDTO;
import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.user.model.dto.EmailRegisterCommandDTO;
import com.gameapi.user.model.dto.PhoneRegisterCommandDTO;
import com.gameapi.user.model.dto.RegisterPolicyDTO;
import com.gameapi.user.model.dto.RegisterResultDTO;
import com.gameapi.user.service.RegisterService;
import com.gameapi.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;

/** 编排公开注册、签发 Token 与零余额开户。 */
@RequiredArgsConstructor
public class AuthRegisterService {

    private final RegisterService registerService;
    private final AuthConfigService authConfigService;
    private final WalletService walletService;

    /**
     * 手机号注册并开户。
     *
     * @param command 注册命令，策略由本方法填入
     * @param platform 客户端平台
     * @return 注册结果
     */
    public RegisterResultDTO registerPhone(PhoneRegisterCommandDTO command, String platform) {
        RegisterResultDTO created = registerService.registerPhone(PhoneRegisterCommandDTO.builder()
                .phone(command.getPhone())
                .countryCode(command.getCountryCode())
                .verifyToken(command.getVerifyToken())
                .agreementAccepted(command.getAgreementAccepted())
                .agreementVersion(command.getAgreementVersion())
                .password(command.getPassword())
                .registerIp(command.getRegisterIp())
                .policy(policy(platform))
                .build());
        walletService.openInternal(created.getUserId());
        return created;
    }

    /**
     * 邮箱注册并开户。
     *
     * @param command 注册命令，策略由本方法填入
     * @param platform 客户端平台
     * @return 注册结果
     */
    public RegisterResultDTO registerEmail(EmailRegisterCommandDTO command, String platform) {
        RegisterResultDTO created = registerService.registerEmail(EmailRegisterCommandDTO.builder()
                .email(command.getEmail())
                .verifyToken(command.getVerifyToken())
                .agreementAccepted(command.getAgreementAccepted())
                .agreementVersion(command.getAgreementVersion())
                .password(command.getPassword())
                .registerIp(command.getRegisterIp())
                .policy(policy(platform))
                .build());
        walletService.openInternal(created.getUserId());
        return created;
    }

    private RegisterPolicyDTO policy(String platform) {
        AuthConfigSnapshotDTO snapshot = authConfigService.readPublished(platform);
        return RegisterPolicyDTO.builder()
                .phoneRegister(snapshot.isPhoneRegister())
                .emailRegister(snapshot.isEmailRegister())
                .agreementVersion(snapshot.getAgreementVersion())
                .registerMustAcceptAgreement(snapshot.isRegisterMustAcceptAgreement())
                .build();
    }
}
