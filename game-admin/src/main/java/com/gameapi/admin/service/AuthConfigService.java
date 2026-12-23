package com.gameapi.admin.service;

import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.enums.AuthConfigKey;
import com.gameapi.admin.enums.AuthConfigValues;
import com.gameapi.admin.model.dto.AdminAuditRecord;
import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.AuthConfigRecord;
import com.gameapi.admin.model.dto.AuthConfigSavedDTO;
import com.gameapi.admin.model.dto.AuthConfigSnapshotDTO;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;
import java.util.List;
import java.util.Map;

/** 读取与发布登录注册配置。 */
public final class AuthConfigService {

    static final int REASON_MAX_LENGTH = 255;

    private final AuthConfigStore configStore;
    private final AdminAuditStore auditStore;
    private final AdminAuthService authService;
    private final AuthConfigPublishedCache publishedCache;

    /**
     * 构造配置服务。
     *
     * @param configStore 配置存储
     * @param auditStore 审计存储
     * @param authService 认证服务
     */
    public AuthConfigService(AuthConfigStore configStore, AdminAuditStore auditStore, AdminAuthService authService) {
        this.configStore = configStore;
        this.auditStore = auditStore;
        this.authService = authService;
        this.publishedCache = new AuthConfigPublishedCache();
    }

    /**
     * 读取当前已发布配置，并按平台裁剪 Apple 入口。
     *
     * @param platform 客户端平台
     * @return 配置快照
     */
    public AuthConfigSnapshotDTO readPublished(String platform) {
        List<AuthConfigRecord> rows =
                publishedCache.getOrLoad(() -> configStore.findByKeys(AuthConfigValues.catalogKeys()));
        return AuthConfigValues.snapshot(rows, platform);
    }

    /**
     * 发布一个可写配置键。
     *
     * @param identity 当前后台身份
     * @param configKey 配置键
     * @param value 新值
     * @param reason 原因
     * @return 发布结果
     */
    public AuthConfigSavedDTO save(AdminIdentityDTO identity, String configKey, String value, String reason) {
        authService.requirePermission(identity, AdminPermissionCode.AUTH_CONFIG_SAVE);
        String trimmedReason = requireReason(reason);
        AuthConfigKey key = requireWritableKey(configKey);
        String normalized = AuthConfigValues.normalize(key, value);
        AuthConfigSavedDTO saved =
                configStore.inPublishLock(() -> publishLocked(identity, key, normalized, trimmedReason));
        publishedCache.invalidate();
        return saved;
    }

    /**
     * 失效已发布配置缓存。
     */
    public void invalidatePublishedCache() {
        publishedCache.invalidate();
    }

    private AuthConfigSavedDTO publishLocked(
            AdminIdentityDTO identity, AuthConfigKey key, String normalized, String reason) {
        List<AuthConfigRecord> rows = configStore.findByKeys(AuthConfigValues.catalogKeys());
        Map<String, String> current = AuthConfigValues.index(rows);
        AuthConfigValues.requireRemainingMethods(key, normalized, current);
        String before = current.getOrDefault(key.key(), key.defaultValue());
        int version = configStore.publish(key.key(), normalized);
        auditStore.insertAudit(AdminAuditRecord.builder()
                .operatorId(identity.getOperatorId())
                .action(AdminPermissionCode.AUTH_CONFIG_SAVE.code())
                .reason(reason)
                .beforeValue(key.key() + "=" + before)
                .afterValue(key.key() + "=" + normalized)
                .build());
        return AuthConfigSavedDTO.builder()
                .result(true)
                .configKey(key.key())
                .value(normalized)
                .configVersion(version)
                .build();
    }

    private static String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.REASON_REQUIRED.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        if (reason.length() > REASON_MAX_LENGTH) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return reason.trim();
    }

    private static AuthConfigKey requireWritableKey(String configKey) {
        AuthConfigKey key = AuthConfigKey.fromKey(configKey);
        if (key == null || key == AuthConfigKey.CONFIG_VERSION) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    ApiMessages.AUTH_CONFIG_KEY_INVALID.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
        if (key.readonly()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.AUTH_CONFIG_READONLY.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return key;
    }
}
