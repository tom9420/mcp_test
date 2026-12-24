package com.gameapi.user.service;

import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.EmailPasswordLoginCommandDTO;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.LoginPolicyDTO;
import com.gameapi.user.model.dto.LoginResultDTO;
import com.gameapi.user.model.dto.PasswordLockRecordDTO;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/** 邮箱密码登录。未注册与密码错误使用同一对外口径。 */
public final class PasswordLoginService {

    private final UserStore userStore;
    private final UserLoginAccountStore loginAccountStore;
    private final LoginStore loginStore;
    private final PasswordHasher passwordHasher;
    private final LoginSessionService sessionService;

    /**
     * 构造密码登录服务。
     *
     * @param userStore 用户存储
     * @param loginAccountStore 登录身份存储
     * @param loginStore 登录存储
     * @param passwordHasher 密码哈希器
     * @param sessionService 登录会话
     */
    public PasswordLoginService(
            UserStore userStore,
            UserLoginAccountStore loginAccountStore,
            LoginStore loginStore,
            PasswordHasher passwordHasher,
            LoginSessionService sessionService) {
        this.userStore = userStore;
        this.loginAccountStore = loginAccountStore;
        this.loginStore = loginStore;
        this.passwordHasher = passwordHasher;
        this.sessionService = sessionService;
    }

    /**
     * 邮箱密码登录。
     *
     * @param command 登录命令
     * @return 登录结果
     */
    public LoginResultDTO login(EmailPasswordLoginCommandDTO command) {
        LoginPolicyDTO policy = requirePolicy(command.getPolicy());
        if (!policy.isEmailPasswordLogin()) {
            throw LoginFaults.methodDisabled();
        }
        String email = VerifyCodeNormalizer.requireTarget(VerifyCodeScene.EMAIL_LOGIN, command.getEmail(), null);
        Optional<LoginAccountDTO> found = loginAccountStore.findLoginByEmail(email);
        if (found.isEmpty()) {
            throw LoginFaults.passwordInvalid();
        }
        LoginAccountDTO account = found.get();
        Optional<String> hash = userStore.findPasswordHash(account.getUserId());
        if (hash.isEmpty()) {
            throw LoginFaults.passwordNotSet();
        }
        verifyPassword(account.getUserId(), command.getPassword(), hash.get(), policy);
        return sessionService.complete(account, command.getDeviceId(), command.getPlatform());
    }

    private void verifyPassword(long userId, String password, String hash, LoginPolicyDTO policy) {
        rejectIfLocked(userId, policy);
        boolean matched = passwordHasher.matches(password, hash);
        applyMatch(userId, matched, policy);
    }

    private void rejectIfLocked(long userId, LoginPolicyDTO policy) {
        AtomicReference<RuntimeException> failure = new AtomicReference<>();
        loginStore.mutatePasswordLock(userId, current -> prepareOrReject(current, policy, failure));
        throwIfFailed(failure);
    }

    private void applyMatch(long userId, boolean matched, LoginPolicyDTO policy) {
        AtomicReference<RuntimeException> failure = new AtomicReference<>();
        loginStore.mutatePasswordLock(userId, current -> applyPrepared(current, matched, policy, failure));
        throwIfFailed(failure);
    }

    private static PasswordLockRecordDTO prepareOrReject(
            PasswordLockRecordDTO current, LoginPolicyDTO policy, AtomicReference<RuntimeException> failure) {
        PasswordLockRecordDTO prepared = prepare(current, policy);
        if (PasswordLockRules.lockedNow(prepared, PasswordLockRules.utcNow())) {
            failure.set(LoginFaults.passwordLocked());
        }
        return prepared;
    }

    private static PasswordLockRecordDTO applyPrepared(
            PasswordLockRecordDTO current,
            boolean matched,
            LoginPolicyDTO policy,
            AtomicReference<RuntimeException> failure) {
        LocalDateTime nowUtc = PasswordLockRules.utcNow();
        PasswordLockRecordDTO prepared = prepare(current, policy);
        if (PasswordLockRules.lockedNow(prepared, nowUtc)) {
            failure.set(LoginFaults.passwordLocked());
            return prepared;
        }
        if (matched) {
            return PasswordLockRules.clearOnSuccess(prepared);
        }
        PasswordLockRecordDTO failed = PasswordLockRules.recordFailure(prepared, policy, nowUtc);
        if (PasswordLockRules.lockedNow(failed, nowUtc)) {
            failure.set(LoginFaults.passwordLocked());
        } else {
            failure.set(LoginFaults.passwordInvalid());
        }
        return failed;
    }

    private static PasswordLockRecordDTO prepare(PasswordLockRecordDTO current, LoginPolicyDTO policy) {
        return PasswordLockRules.prepare(current, PasswordLockRules.utcNow(), policy.getPasswordDailyUnlockCycles());
    }

    private static void throwIfFailed(AtomicReference<RuntimeException> failure) {
        RuntimeException thrown = failure.get();
        if (thrown != null) {
            throw thrown;
        }
    }

    private static LoginPolicyDTO requirePolicy(LoginPolicyDTO policy) {
        if (policy == null) {
            throw LoginFaults.methodDisabled();
        }
        return policy;
    }
}
