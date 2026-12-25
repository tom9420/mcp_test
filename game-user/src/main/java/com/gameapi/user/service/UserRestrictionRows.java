package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.enums.UserRestrictionStatus;
import com.gameapi.user.model.dto.UserRestrictionCommandDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.model.entity.UserRestrictionEntity;
import java.net.HttpURLConnection;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** 限制行与记录之间的转换。 */
final class UserRestrictionRows {

    private UserRestrictionRows() {
        // 禁止实例化。
    }

    static UserRestrictionEntity seedRow(
            UserRestrictionCommandDTO command, LocalDateTime now, SnowflakeIdGenerator idGenerator) {
        UserRestrictionEntity row = new UserRestrictionEntity();
        row.setRestrictionId(idGenerator.nextId());
        row.setUserId(command.getUserId());
        row.setRestrictionType(command.typeName());
        row.setStatus(UserRestrictionStatus.LIFTED.code());
        row.setReason(command.getReason());
        row.setRemark(command.getRemark());
        row.setExpireAt(now);
        row.setOperatorId(command.getOperatorId());
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        return row;
    }

    static boolean sameActive(UserRestrictionEntity current, UserRestrictionCommandDTO command, LocalDateTime now) {
        return current.effectiveAt(now)
                && current.reasonEquals(command.getReason())
                && current.storedDurationSeconds() == command.getDurationSeconds();
    }

    static UserRestrictionRecordDTO toRecord(UserRestrictionEntity row) {
        return UserRestrictionRecordDTO.builder()
                .restrictionId(row.getRestrictionId())
                .userId(row.getUserId())
                .restrictionType(row.getRestrictionType())
                .status(row.getStatus() == null ? 0 : row.getStatus())
                .reason(row.getReason())
                .remark(blankToNull(row.getRemark()))
                .expireAt(row.getExpireAt())
                .updatedAt(row.getUpdatedAt())
                .build();
    }

    static String summary(UserRestrictionEntity row) {
        return row.getRestrictionType() + ":" + row.getStatus() + ":" + row.getReason();
    }

    static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }

    static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }

    static ApiException userMissing() {
        return new ApiException(
                ApiCodes.NOT_FOUND, ApiMessages.USER_NOT_FOUND.text(), HttpURLConnection.HTTP_NOT_FOUND);
    }
}
