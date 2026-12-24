package com.gameapi.boot.api.service;

import com.gameapi.admin.model.dto.AuthConfigSnapshotDTO;
import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.user.model.dto.EmailPasswordSetCommandDTO;
import com.gameapi.user.model.dto.PasswordPolicyDTO;
import com.gameapi.user.model.dto.PasswordSetResultDTO;
import com.gameapi.user.model.dto.ProfilePasswordSetCommandDTO;
import com.gameapi.user.service.EmailPasswordSetService;
import lombok.RequiredArgsConstructor;

/** 编排设密与找回，并读取已发布密码规则。 */
@RequiredArgsConstructor
public class AuthPasswordService {

    private final EmailPasswordSetService emailPasswordSetService;
    private final AuthConfigService authConfigService;

    /**
     * 登录注册路径设置或找回密码。
     *
     * @param command 设密命令
     * @param platform 客户端平台
     * @return 设密结果
     */
    public PasswordSetResultDTO applyByToken(EmailPasswordSetCommandDTO command, String platform) {
        return emailPasswordSetService.setByToken(EmailPasswordSetCommandDTO.builder()
                .email(command.getEmail())
                .verifyToken(command.getVerifyToken())
                .newPassword(command.getNewPassword())
                .confirmPassword(command.getConfirmPassword())
                .source(command.getSource())
                .userId(command.getUserId())
                .policy(policy(platform))
                .build());
    }

    /**
     * 个人中心路径设置密码。
     *
     * @param command 设密命令
     * @param platform 客户端平台
     * @return 设密结果
     */
    public PasswordSetResultDTO applyByEmailCode(ProfilePasswordSetCommandDTO command, String platform) {
        return emailPasswordSetService.setByEmailCode(ProfilePasswordSetCommandDTO.builder()
                .userId(command.getUserId())
                .emailCode(command.getEmailCode())
                .newPassword(command.getNewPassword())
                .confirmPassword(command.getConfirmPassword())
                .policy(policy(platform))
                .build());
    }

    private PasswordPolicyDTO policy(String platform) {
        AuthConfigSnapshotDTO snapshot = authConfigService.readPublished(platform);
        return PasswordPolicyDTO.builder()
                .passwordMinLength(snapshot.getPasswordMinLength())
                .passwordMaxLength(snapshot.getPasswordMaxLength())
                .passwordRequireLetterAndDigit(snapshot.isPasswordRequireLetterAndDigit())
                .codeFailInvalidateCount(snapshot.getCodeFailInvalidateCount())
                .build();
    }
}
