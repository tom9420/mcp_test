package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.constant.AdminUserLimits;
import com.gameapi.user.enums.UserRestrictionStatus;
import com.gameapi.user.enums.UserRestrictionType;
import com.gameapi.user.model.dto.UserRestrictionCommandDTO;
import com.gameapi.user.model.dto.UserRestrictionSavedDTO;
import java.net.HttpURLConnection;

/** 校验限制入参并执行状态机。 */
public final class UserRestrictionService {

    private final UserRestrictionStore restrictionStore;

    /**
     * 构造限制服务。
     *
     * @param restrictionStore 限制存储
     */
    public UserRestrictionService(UserRestrictionStore restrictionStore) {
        this.restrictionStore = restrictionStore;
    }

    /**
     * 施加或解除限制。缺原因或有效期时不写库。
     *
     * @param command 规范化命令
     * @return 写入结果
     */
    public UserRestrictionSavedDTO update(UserRestrictionCommandDTO command) {
        UserRestrictionType type = requireType(command.typeName());
        UserRestrictionStatus action = command.getStatus();
        if (action == null) {
            throw bad("status is invalid");
        }
        String normalizedReason = requireReason(command.getReason());
        String normalizedRemark = normalizeRemark(command.getRemark());
        Long duration = requireDuration(action, command.getDurationSeconds());
        return restrictionStore.apply(UserRestrictionCommandDTO.builder()
                .userId(command.getUserId())
                .restrictionType(type)
                .status(action)
                .reason(normalizedReason)
                .durationSeconds(duration)
                .remark(normalizedRemark)
                .operatorId(command.getOperatorId())
                .build());
    }

    private static UserRestrictionType requireType(String raw) {
        UserRestrictionType type = UserRestrictionType.fromRaw(raw);
        if (type == null) {
            throw bad("restrictionType is invalid");
        }
        return type;
    }

    private static String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.REASON_REQUIRED.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        String trimmed = reason.trim();
        requireSafeText(trimmed, "reason");
        return trimmed;
    }

    private static String normalizeRemark(String remark) {
        if (remark == null || remark.isBlank()) {
            return null;
        }
        String trimmed = remark.trim();
        requireSafeText(trimmed, "remark");
        return trimmed;
    }

    private static Long requireDuration(UserRestrictionStatus action, Long durationSeconds) {
        if (action == UserRestrictionStatus.LIFTED) {
            return durationSeconds;
        }
        if (durationSeconds == null || durationSeconds < AdminUserLimits.MIN_DURATION_SECONDS) {
            throw bad("duration is required");
        }
        if (AdminUserLimits.durationOutOfRange(durationSeconds)) {
            throw bad("duration is invalid");
        }
        return durationSeconds;
    }

    private static void requireSafeText(String value, String field) {
        if (AdminUserLimits.textTooLong(value)) {
            throw bad(field + " is too long");
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) {
                throw bad(field + " contains illegal characters");
            }
        }
    }

    private static ApiException bad(String message) {
        return new ApiException(ApiCodes.BAD_REQUEST, message, HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
