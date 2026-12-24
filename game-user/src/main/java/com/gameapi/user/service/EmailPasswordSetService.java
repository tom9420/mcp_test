package com.gameapi.user.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.user.enums.EmailPasswordSource;
import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.EmailPasswordSetCommandDTO;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.PasswordPolicyDTO;
import com.gameapi.user.model.dto.PasswordSetResultDTO;
import com.gameapi.user.model.dto.ProfilePasswordSetCommandDTO;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;

/** 设置或找回邮箱密码。两条入口共用规则、哈希写入与清锁。 */
public final class EmailPasswordSetService {

    private static final long ANONYMOUS_USER_ID = 0L;

    private final UserLoginAccountStore loginAccountStore;
    private final PasswordProofStore proofStore;
    private final VerifyCodeHasher verifyCodeHasher;
    private final PasswordHasher passwordHasher;
    private final LoginStore loginStore;

    /**
     * 构造设密服务。
     *
     * @param loginAccountStore 登录身份存储
     * @param proofStore 设密证明材料
     * @param verifyCodeHasher 验证码哈希器
     * @param passwordHasher 密码哈希器
     * @param loginStore 登录存储
     */
    public EmailPasswordSetService(
            UserLoginAccountStore loginAccountStore,
            PasswordProofStore proofStore,
            VerifyCodeHasher verifyCodeHasher,
            PasswordHasher passwordHasher,
            LoginStore loginStore) {
        this.loginAccountStore = loginAccountStore;
        this.proofStore = proofStore;
        this.verifyCodeHasher = verifyCodeHasher;
        this.passwordHasher = passwordHasher;
        this.loginStore = loginStore;
    }

    /**
     * 登录注册路径设置或找回密码。
     *
     * @param command 设密命令
     * @return 设密结果
     */
    public PasswordSetResultDTO setByToken(EmailPasswordSetCommandDTO command) {
        EmailPasswordPolicy.requireValid(command.getNewPassword(), command.getConfirmPassword(), command.getPolicy());
        EmailPasswordSource source = EmailPasswordSource.fromRaw(command.getSource());
        if (source == null) {
            throw PasswordSetFaults.sourceInvalid();
        }
        String email = VerifyCodeNormalizer.requireTarget(VerifyCodeScene.EMAIL_LOGIN, command.getEmail(), null);
        if (source == EmailPasswordSource.RESET) {
            consumeToken(command.getVerifyToken(), VerifyCodeScene.EMAIL_PASSWORD_RESET, email);
        }
        LoginAccountDTO account = resolveAccount(source, email, command.getUserId());
        if (source == EmailPasswordSource.PROFILE) {
            consumeToken(command.getVerifyToken(), VerifyCodeScene.EMAIL_PASSWORD_SET, email);
        }
        persistPassword(account.getUserId(), command.getNewPassword());
        return PasswordSetResultDTO.builder()
                .passwordSet(true)
                .resetResult(source == EmailPasswordSource.RESET)
                .build();
    }

    /**
     * 个人中心路径设置密码。
     *
     * @param command 设密命令
     * @return 设密结果
     */
    public PasswordSetResultDTO setByEmailCode(ProfilePasswordSetCommandDTO command) {
        EmailPasswordPolicy.requireValid(command.getNewPassword(), command.getConfirmPassword(), command.getPolicy());
        LoginAccountDTO account = requireLoggedInAccount(command.getUserId());
        consumeCurrentCode(account.getEmail(), command.getEmailCode(), command.getPolicy());
        persistPassword(account.getUserId(), command.getNewPassword());
        return PasswordSetResultDTO.builder()
                .passwordSet(true)
                .resetResult(false)
                .build();
    }

    /**
     * 校验已登录用户能否向目标邮箱发送设密验证码。
     *
     * @param userId 当前用户
     * @param email 规范化邮箱
     */
    public void requirePasswordSetTarget(long userId, String email) {
        LoginAccountDTO account = requireLoggedInAccount(userId);
        if (!account.getEmail().equals(email)) {
            throw PasswordSetFaults.emailMismatch();
        }
    }

    private LoginAccountDTO resolveAccount(EmailPasswordSource source, String email, long userId) {
        if (source == EmailPasswordSource.PROFILE) {
            LoginAccountDTO account = requireLoggedInAccount(userId);
            if (!account.getEmail().equals(email)) {
                throw PasswordSetFaults.emailMismatch();
            }
            return account;
        }
        LoginAccountDTO account =
                loginAccountStore.findLoginByEmail(email).orElseThrow(PasswordSetFaults::tokenInvalid);
        requireActive(account);
        return account;
    }

    private LoginAccountDTO requireLoggedInAccount(long userId) {
        if (userId <= ANONYMOUS_USER_ID) {
            throw PasswordSetFaults.unauthorized();
        }
        LoginAccountDTO account = loginAccountStore.findLoginById(userId).orElseThrow(PasswordSetFaults::unauthorized);
        requireActive(account);
        if (account.getEmail() == null || account.getEmail().isBlank()) {
            throw PasswordSetFaults.emailRequired();
        }
        return account;
    }

    private static void requireActive(LoginAccountDTO account) {
        if (account.getStatus() != AccountStatus.NORMAL.code()) {
            throw LoginFaults.accountDisabled();
        }
    }

    private void consumeToken(String verifyToken, VerifyCodeScene scene, String email) {
        if (verifyToken == null || verifyToken.isBlank()) {
            throw PasswordSetFaults.tokenInvalid();
        }
        pingStore();
        boolean consumed =
                proofStore.consumeVerifyToken(verifyCodeHasher.hashToken(verifyToken.trim()), scene.name(), email);
        if (!consumed) {
            throw PasswordSetFaults.tokenInvalid();
        }
    }

    private void consumeCurrentCode(String email, String emailCode, PasswordPolicyDTO policy) {
        pingStore();
        VerifyCodeRecordDTO record = proofStore.findCurrent(VerifyCodeChannel.EMAIL, email);
        if (record == null || !VerifyCodeScene.EMAIL_PASSWORD_SET.name().equals(record.getScene())) {
            throw PasswordSetFaults.codeInvalid();
        }
        String actual = verifyCodeHasher.hashCode(record.getCodeRequestId(), emailCode == null ? "" : emailCode);
        if (!verifyCodeHasher.matches(record.getCodeHash(), actual)) {
            proofStore.incrementFail(record, VerifyCodeChannel.EMAIL, policy.getCodeFailInvalidateCount());
            throw PasswordSetFaults.codeInvalid();
        }
        if (!proofStore.consumeCode(record, VerifyCodeChannel.EMAIL)) {
            throw PasswordSetFaults.codeInvalid();
        }
    }

    private void persistPassword(long userId, String newPassword) {
        String passwordHash = passwordHasher.hash(newPassword);
        loginAccountStore.savePasswordHash(userId, passwordHash);
        loginStore.clearPasswordLock(userId);
    }

    private void pingStore() {
        try {
            proofStore.ping();
        } catch (IllegalStateException ex) {
            throw PasswordSetFaults.storeUnavailable(ex);
        }
    }
}
