package com.gameapi.admin.service;

import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.AdminJwtClaims;
import com.gameapi.admin.model.dto.AdminLoginDTO;
import com.gameapi.admin.model.dto.AdminOperatorRecord;
import com.gameapi.admin.model.dto.AdminRoleRecord;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.service.PasswordHasher;
import java.net.HttpURLConnection;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** 后台登录、身份校验与登出。 */
public final class AdminAuthService {

    static final int MAX_FAILURES = 5;

    static final int LOCK_MINUTES = 15;

    private final AdminOperatorStore operatorStore;
    private final AdminRoleStore roleStore;
    private final PasswordHasher passwordHasher;
    private final AdminJwtService jwtService;
    private final AdminBootstrapSettings bootstrapSettings;

    /**
     * 构造认证服务。
     *
     * @param operatorStore 操作员存储
     * @param roleStore 角色存储
     * @param passwordHasher 密码哈希
     * @param jwtService JWT
     * @param bootstrapSettings 部署种子
     */
    public AdminAuthService(
            AdminOperatorStore operatorStore,
            AdminRoleStore roleStore,
            PasswordHasher passwordHasher,
            AdminJwtService jwtService,
            AdminBootstrapSettings bootstrapSettings) {
        this.operatorStore = operatorStore;
        this.roleStore = roleStore;
        this.passwordHasher = passwordHasher;
        this.jwtService = jwtService;
        this.bootstrapSettings = bootstrapSettings;
    }

    /**
     * 启动时确保目录与唯一超管种子存在。
     */
    public void bootstrap() {
        roleStore.ensureCatalog();
        if (operatorStore.hasSuperAdmin()) {
            return;
        }
        String username = bootstrapSettings.getUsername();
        String password = bootstrapSettings.getPassword();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("admin bootstrap credentials are required");
        }
        AdminPasswordPolicy.requireValid(password);
        operatorStore.createOperator(username.trim(), passwordHasher.hash(password), "SUPER_ADMIN");
    }

    /**
     * 账号密码登录并签发 JWT。
     *
     * @param loginName 登录名
     * @param password 明文密码
     * @return 登录结果
     */
    public AdminLoginDTO login(String loginName, String password) {
        AdminPasswordPolicy.requireValid(password);
        AdminOperatorRecord operator =
                operatorStore.findByLoginName(loginName).orElseThrow(AdminAuthService::loginFailed);
        rejectUnavailable(operator);
        if (!passwordHasher.matches(password, operator.getPasswordHash())) {
            registerFailure(operator);
            throw loginFailed();
        }
        AdminRoleRecord role = requireActiveRole(operator.getOperatorId());
        operatorStore.clearLoginFailure(operator.getOperatorId());
        String token = jwtService.issue(operator.getOperatorId(), operator.getTokenVersion());
        return AdminLoginDTO.builder()
                .operatorId(operator.getOperatorId())
                .token(token)
                .roleCode(role.getRoleCode())
                .build();
    }

    /**
     * 校验 JWT，并按库中最新状态与权限返回身份。
     *
     * @param token JWT
     * @return 当前身份
     */
    public AdminIdentityDTO requireIdentity(String token) {
        AdminJwtClaims claims = jwtService.validate(token);
        AdminOperatorRecord operator =
                operatorStore.findById(claims.getOperatorId()).orElseThrow(this::unauthorized);
        if (operator.getTokenVersion() != claims.getTokenVersion()) {
            throw unauthorized();
        }
        rejectUnavailable(operator);
        AdminRoleRecord role = requireActiveRole(operator.getOperatorId());
        return AdminIdentityDTO.builder()
                .operatorId(operator.getOperatorId())
                .loginName(operator.getLoginName())
                .roleCode(role.getRoleCode())
                .permissions(role.getPermissionCodes())
                .build();
    }

    /**
     * 要求当前身份具备指定权限。
     *
     * @param identity 当前身份
     * @param permission 权限
     */
    public void requirePermission(AdminIdentityDTO identity, AdminPermissionCode permission) {
        if (identity.getPermissions() == null || !identity.getPermissions().contains(permission.code())) {
            throw new ApiException(ApiCodes.FORBIDDEN, ApiMessages.FORBIDDEN.text(), HttpURLConnection.HTTP_FORBIDDEN);
        }
    }

    /**
     * 登出并使当前 JWT 失效。
     *
     * @param operatorId 操作员 ID
     */
    public void logout(long operatorId) {
        operatorStore.bumpTokenVersion(operatorId);
    }

    private void registerFailure(AdminOperatorRecord operator) {
        int failed = operator.getFailedCount() + 1;
        LocalDateTime lockedUntil = null;
        if (failed >= MAX_FAILURES) {
            lockedUntil =
                    LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC).plusMinutes(LOCK_MINUTES);
        }
        operatorStore.recordLoginFailure(operator.getOperatorId(), failed, lockedUntil);
    }

    private void rejectUnavailable(AdminOperatorRecord operator) {
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        if (operator.lockedAt(now)) {
            throw new ApiException(
                    ApiCodes.UNAUTHORIZED, ApiMessages.ADMIN_LOCKED.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
        }
        if (operator.disabled()) {
            throw new ApiException(
                    ApiCodes.UNAUTHORIZED, ApiMessages.ADMIN_DISABLED.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
        }
    }

    private AdminRoleRecord requireActiveRole(long operatorId) {
        AdminRoleRecord role = roleStore.findRoleByOperatorId(operatorId).orElseThrow(this::unauthorized);
        if (role.disabled()) {
            throw new ApiException(
                    ApiCodes.UNAUTHORIZED, ApiMessages.ADMIN_DISABLED.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
        }
        return role;
    }

    private static ApiException loginFailed() {
        return new ApiException(
                ApiCodes.UNAUTHORIZED, ApiMessages.ADMIN_LOGIN_FAILED.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
    }

    private ApiException unauthorized() {
        return new ApiException(
                ApiCodes.UNAUTHORIZED, ApiMessages.INVALID_TOKEN.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
    }
}
