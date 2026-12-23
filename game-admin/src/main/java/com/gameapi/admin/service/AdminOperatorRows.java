package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gameapi.admin.enums.AdminAccountStatus;
import com.gameapi.admin.model.dto.AdminOperatorRecord;
import com.gameapi.admin.model.entity.AdminOperatorEntity;
import com.gameapi.admin.model.entity.AdminOperatorRoleEntity;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.service.PasswordHasher;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** 后台操作员行映射。 */
final class AdminOperatorRows {

    private AdminOperatorRows() {
        // 禁止实例化。
    }

    static LambdaQueryWrapper<AdminOperatorEntity> query() {
        return new LambdaQueryWrapper<AdminOperatorEntity>()
                .select(
                        AdminOperatorEntity::getOperatorId,
                        AdminOperatorEntity::getLoginName,
                        AdminOperatorEntity::getPasswordHash,
                        AdminOperatorEntity::getStatus,
                        AdminOperatorEntity::getFailedCount,
                        AdminOperatorEntity::getLockedUntil,
                        AdminOperatorEntity::getTokenVersion);
    }

    static AdminOperatorEntity newOperator(long operatorId, String loginName, String passwordHash, LocalDateTime now) {
        AdminOperatorEntity operator = new AdminOperatorEntity();
        operator.setOperatorId(operatorId);
        operator.setLoginName(loginName);
        operator.setPasswordHash(passwordHash);
        operator.setPasswordAlgo(PasswordHasher.ALGO);
        operator.setStatus(AdminAccountStatus.NORMAL.code());
        operator.setFailedCount(0);
        operator.setTokenVersion(1);
        operator.setCreatedAt(now);
        operator.setUpdatedAt(now);
        return operator;
    }

    static AdminOperatorRoleEntity newBinding(long operatorId, long roleId) {
        AdminOperatorRoleEntity binding = new AdminOperatorRoleEntity();
        binding.setOperatorId(operatorId);
        binding.setRoleId(roleId);
        return binding;
    }

    static AdminOperatorRecord toRecord(AdminOperatorEntity entity) {
        return AdminOperatorRecord.builder()
                .operatorId(entity.getOperatorId())
                .loginName(entity.getLoginName())
                .passwordHash(entity.getPasswordHash())
                .status(entity.getStatus())
                .failedCount(entity.getFailedCount())
                .lockedUntil(entity.getLockedUntil())
                .tokenVersion(entity.getTokenVersion())
                .build();
    }

    static LocalDateTime nowUtc() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
