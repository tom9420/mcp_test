package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.VerifyCodeMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.constant.RegisterLimits;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.EmailRegisterCommandDTO;
import com.gameapi.user.model.dto.PhoneRegisterCommandDTO;
import com.gameapi.user.model.dto.RegisterPolicyDTO;
import com.gameapi.user.model.dto.RegisterResultDTO;
import com.gameapi.user.model.dto.RegisteredAccountCommandDTO;
import com.gameapi.user.model.dto.UserRecord;
import java.net.HttpURLConnection;

/** 手机号与邮箱公开注册。不采集密码，不写凭证。 */
public final class RegisterService {

    private final UserStore userStore;
    private final AccessTokenService accessTokenService;
    private final VerifyCodeStore verifyCodeStore;
    private final VerifyCodeHasher hasher;

    /**
     * 构造注册服务。
     *
     * @param userStore 用户存储
     * @param accessTokenService Token 服务
     * @param verifyCodeStore 验证码存储
     * @param hasher 令牌哈希器
     */
    public RegisterService(
            UserStore userStore,
            AccessTokenService accessTokenService,
            VerifyCodeStore verifyCodeStore,
            VerifyCodeHasher hasher) {
        this.userStore = userStore;
        this.accessTokenService = accessTokenService;
        this.verifyCodeStore = verifyCodeStore;
        this.hasher = hasher;
    }

    /**
     * 手机号注册。
     *
     * @param command 注册命令
     * @return 用户与 Token
     */
    public RegisterResultDTO registerPhone(PhoneRegisterCommandDTO command) {
        rejectPassword(command.getPassword());
        RegisterPolicyDTO policy = requirePolicy(command.getPolicy());
        requireAgreement(command.getAgreementAccepted(), command.getAgreementVersion(), policy);
        if (!policy.isPhoneRegister()) {
            throw RegisterFaults.methodDisabled();
        }
        String targetKey = VerifyCodeNormalizer.requireTarget(
                VerifyCodeScene.PHONE_REGISTER, command.getPhone(), command.getCountryCode());
        consumeToken(command.getVerifyToken(), VerifyCodeScene.PHONE_REGISTER, targetKey);
        String[] parts = splitPhone(targetKey);
        UserRecord created = userStore.createRegistered(RegisteredAccountCommandDTO.builder()
                .registerMethod(RegisterMethod.PHONE)
                .countryCode(parts[0])
                .phone(parts[1])
                .agreementVersion(policy.getAgreementVersion())
                .registerIp(blankToNull(command.getRegisterIp()))
                .build());
        return issue(created.getUserId());
    }

    /**
     * 邮箱注册。
     *
     * @param command 注册命令
     * @return 用户与 Token
     */
    public RegisterResultDTO registerEmail(EmailRegisterCommandDTO command) {
        rejectPassword(command.getPassword());
        RegisterPolicyDTO policy = requirePolicy(command.getPolicy());
        requireAgreement(command.getAgreementAccepted(), command.getAgreementVersion(), policy);
        if (!policy.isEmailRegister()) {
            throw RegisterFaults.methodDisabled();
        }
        String email = VerifyCodeNormalizer.requireTarget(VerifyCodeScene.EMAIL_REGISTER, command.getEmail(), null);
        consumeToken(command.getVerifyToken(), VerifyCodeScene.EMAIL_REGISTER, email);
        UserRecord created = userStore.createRegistered(RegisteredAccountCommandDTO.builder()
                .registerMethod(RegisterMethod.EMAIL)
                .email(email)
                .agreementVersion(policy.getAgreementVersion())
                .registerIp(blankToNull(command.getRegisterIp()))
                .build());
        return issue(created.getUserId());
    }

    private void consumeToken(String verifyToken, VerifyCodeScene scene, String targetKey) {
        if (verifyToken == null || verifyToken.isBlank()) {
            throw RegisterFaults.tokenInvalid();
        }
        pingStore();
        boolean consumed =
                verifyCodeStore.consumeVerifyToken(hasher.hashToken(verifyToken.trim()), scene.name(), targetKey);
        if (!consumed) {
            throw RegisterFaults.tokenInvalid();
        }
    }

    private RegisterResultDTO issue(long userId) {
        return RegisterResultDTO.builder()
                .userId(userId)
                .token(accessTokenService.issue(userId))
                .passwordSet(false)
                .build();
    }

    private void pingStore() {
        try {
            verifyCodeStore.ping();
        } catch (IllegalStateException ex) {
            throw RegisterFaults.storeUnavailable(ex);
        }
    }

    private static void rejectPassword(String password) {
        if (password != null && !password.isBlank()) {
            throw RegisterFaults.passwordForbidden();
        }
    }

    private static RegisterPolicyDTO requirePolicy(RegisterPolicyDTO policy) {
        if (policy == null
                || policy.getAgreementVersion() == null
                || policy.getAgreementVersion().isBlank()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return policy;
    }

    private static void requireAgreement(Boolean accepted, String version, RegisterPolicyDTO policy) {
        if (policy.isRegisterMustAcceptAgreement() && !Boolean.TRUE.equals(accepted)) {
            throw RegisterFaults.agreementRequired();
        }
        if (!RegisterLimits.agreementFormatOk(version) || !version.trim().equals(policy.getAgreementVersion())) {
            throw RegisterFaults.agreementMismatch();
        }
    }

    private static String[] splitPhone(String targetKey) {
        int split = targetKey.indexOf(':');
        if (split <= 0 || split == targetKey.length() - 1) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    VerifyCodeMessages.CODE_TARGET_INVALID.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return new String[] {targetKey.substring(0, split), targetKey.substring(split + 1)};
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > RegisterLimits.REGISTER_IP_MAX_LENGTH) {
            return trimmed.substring(0, RegisterLimits.REGISTER_IP_MAX_LENGTH);
        }
        return trimmed;
    }
}
