package com.gameapi.admin.service;

import com.gameapi.admin.constant.WalletAdminLimits;
import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.enums.WalletExceptionAction;
import com.gameapi.admin.model.dto.AdminAuditRecord;
import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.WalletExceptionActionRecord;
import com.gameapi.admin.model.dto.WalletExceptionQuery;
import com.gameapi.admin.model.dto.WalletExceptionRecord;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.enums.WalletApiMessages;
import com.gameapi.common.exception.ApiException;
import java.net.HttpURLConnection;
import java.util.List;
import java.util.Optional;

/** 查询异常队列并只记录处理，不改余额。 */
public final class WalletExceptionService {

    private final WalletExceptionStore exceptionStore;
    private final AdminAuditStore auditStore;
    private final AdminAuthService authService;

    /**
     * 构造异常服务。
     *
     * @param exceptionStore 异常存储
     * @param auditStore 审计存储
     * @param authService 认证服务
     */
    public WalletExceptionService(
            WalletExceptionStore exceptionStore, AdminAuditStore auditStore, AdminAuthService authService) {
        this.exceptionStore = exceptionStore;
        this.auditStore = auditStore;
        this.authService = authService;
    }

    /**
     * 查询异常队列。
     *
     * @param identity 当前后台身份
     * @param query 查询条件
     * @return 异常行
     */
    public List<WalletExceptionRecord> list(AdminIdentityDTO identity, WalletExceptionQuery query) {
        authService.requirePermission(identity, AdminPermissionCode.WALLET_EXCEPTION_VIEW);
        return exceptionStore.list(normalizeQuery(query));
    }

    /**
     * 记录异常处理，不改余额。
     *
     * @param identity 当前后台身份
     * @param exceptionId 异常单号
     * @param actionRaw 处理动作
     * @param reason 原因
     * @return 处理记录
     */
    public WalletExceptionActionRecord process(
            AdminIdentityDTO identity, long exceptionId, String actionRaw, String reason) {
        authService.requirePermission(identity, AdminPermissionCode.WALLET_EXCEPTION_PROCESS);
        String trimmedReason = requireReason(reason);
        WalletExceptionAction action = requireAction(actionRaw);
        return exceptionStore.inProcessLock(
                exceptionId, () -> processLocked(identity, exceptionId, action, trimmedReason));
    }

    private WalletExceptionActionRecord processLocked(
            AdminIdentityDTO identity, long exceptionId, WalletExceptionAction action, String reason) {
        WalletExceptionRecord current = exceptionStore.findById(exceptionId).orElseThrow(this::missing);
        Optional<WalletExceptionActionRecord> existing = exceptionStore.findAction(exceptionId, action.name());
        if (existing.isPresent()) {
            return existing.get();
        }
        WalletExceptionActionRecord saved =
                exceptionStore.appendAction(exceptionId, action.name(), reason, identity.getOperatorId());
        auditStore.insertAudit(AdminAuditRecord.builder()
                .operatorId(identity.getOperatorId())
                .action(AdminPermissionCode.WALLET_EXCEPTION_PROCESS.code())
                .reason(reason)
                .beforeValue(WalletAdminLimits.EXCEPTION_AUDIT_PREFIX + exceptionId + ",status=" + current.getStatus())
                .afterValue(WalletAdminLimits.EXCEPTION_AUDIT_PREFIX + exceptionId + ",action=" + action.name())
                .build());
        return saved;
    }

    private static WalletExceptionQuery normalizeQuery(WalletExceptionQuery query) {
        int pageSize = WalletAdminLimits.pageSizeOrDefault(query.getPageSize());
        if (pageSize > WalletAdminLimits.EXCEPTION_PAGE_MAX) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return WalletExceptionQuery.builder()
                .status(query.getStatus())
                .userId(query.getUserId())
                .lastId(query.getLastId())
                .pageSize(pageSize)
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

    private static WalletExceptionAction requireAction(String actionRaw) {
        WalletExceptionAction action = WalletExceptionAction.fromRaw(actionRaw);
        if (action == null) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST,
                    WalletApiMessages.EXCEPTION_ACTION_INVALID.text(),
                    HttpURLConnection.HTTP_BAD_REQUEST);
        }
        return action;
    }

    private ApiException missing() {
        return new ApiException(
                ApiCodes.NOT_FOUND, WalletApiMessages.EXCEPTION_NOT_FOUND.text(), HttpURLConnection.HTTP_NOT_FOUND);
    }
}
