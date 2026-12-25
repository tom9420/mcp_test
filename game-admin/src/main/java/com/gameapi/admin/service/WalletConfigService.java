package com.gameapi.admin.service;

import com.gameapi.admin.constant.WalletAdminLimits;
import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.enums.WalletConfigKey;
import com.gameapi.admin.model.dto.AdminAuditRecord;
import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.WalletConfigRecord;
import com.gameapi.admin.model.dto.WalletConfigSavedDTO;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;
import java.util.List;

/** 读取与发布钱包配置。 */
public final class WalletConfigService {

    private final WalletConfigStore configStore;
    private final AdminAuditStore auditStore;
    private final AdminAuthService authService;
    private final WalletConfigPublishedCache publishedCache;

    /**
     * 构造钱包配置服务。
     *
     * @param configStore 配置存储
     * @param auditStore 审计存储
     * @param authService 认证服务
     */
    public WalletConfigService(
            WalletConfigStore configStore, AdminAuditStore auditStore, AdminAuthService authService) {
        this.configStore = configStore;
        this.auditStore = auditStore;
        this.authService = authService;
        this.publishedCache = new WalletConfigPublishedCache();
    }

    /**
     * 读取当前钱包配置。
     *
     * @param identity 当前后台身份
     * @return 配置行
     */
    public List<WalletConfigRecord> read(AdminIdentityDTO identity) {
        authService.requirePermission(identity, AdminPermissionCode.WALLET_CONFIG_VIEW);
        return publishedCache.getOrLoad(() -> configStore.findByKeys(WalletConfigKey.catalogKeys()));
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
    public WalletConfigSavedDTO save(AdminIdentityDTO identity, String configKey, String value, String reason) {
        authService.requirePermission(identity, AdminPermissionCode.WALLET_CONFIG_SAVE);
        String trimmedReason = requireReason(reason);
        WalletConfigKey key = requireWritableKey(configKey);
        String normalized = key.normalized(value);
        WalletConfigSavedDTO saved =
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

    private WalletConfigSavedDTO publishLocked(
            AdminIdentityDTO identity, WalletConfigKey key, String normalized, String reason) {
        WalletConfigRecord current = configStore.findByKey(key.key()).orElseThrow(WalletConfigService::missingKey);
        int version = configStore.publish(key.key(), normalized);
        auditStore.insertAudit(AdminAuditRecord.builder()
                .operatorId(identity.getOperatorId())
                .action(AdminPermissionCode.WALLET_CONFIG_SAVE.code())
                .reason(reason)
                .beforeValue(key.key() + "=" + current.getConfigValue())
                .afterValue(key.key() + "=" + normalized)
                .build());
        return WalletConfigSavedDTO.builder()
                .publishResult(true)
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
        if (reason.length() > WalletAdminLimits.AUDIT_REASON_MAX) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return reason.trim();
    }

    private static WalletConfigKey requireWritableKey(String configKey) {
        WalletConfigKey key = WalletConfigKey.fromKey(configKey);
        if (key == null || key == WalletConfigKey.CONFIG_VERSION) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    WalletApiMessages.CONFIG_KEY_INVALID.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
        if (key.readonly()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, WalletApiMessages.CONFIG_READONLY.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return key;
    }

    private static ApiException missingKey() {
        return new ApiException(
                ApiCodes.BAD_REQUEST, WalletApiMessages.CONFIG_KEY_INVALID.text(), HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
