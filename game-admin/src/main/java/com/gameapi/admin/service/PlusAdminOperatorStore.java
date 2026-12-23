package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.gameapi.admin.enums.AdminAccountStatus;
import com.gameapi.admin.mapper.AdminOperatorMapper;
import com.gameapi.admin.mapper.AdminOperatorRoleMapper;
import com.gameapi.admin.mapper.AdminRoleMapper;
import com.gameapi.admin.model.dto.AdminOperatorRecord;
import com.gameapi.admin.model.entity.AdminOperatorEntity;
import com.gameapi.admin.model.entity.AdminOperatorRoleEntity;
import com.gameapi.admin.model.entity.AdminRoleEntity;
import com.gameapi.user.service.SnowflakeIdGenerator;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 持久化后台操作员。 */
public final class PlusAdminOperatorStore implements AdminOperatorStore {

    private static final long SUPER_ADMIN_ROLE_ID = 1L;

    private final AdminOperatorMapper operatorMapper;
    private final AdminOperatorRoleMapper operatorRoleMapper;
    private final AdminRoleMapper roleMapper;
    private final TransactionTemplate transactionTemplate;
    private final SnowflakeIdGenerator idGenerator;

    /**
     * 构造操作员存储。
     *
     * @param operatorMapper 操作员 Mapper
     * @param operatorRoleMapper 操作员角色 Mapper
     * @param roleMapper 角色 Mapper
     * @param transactionTemplate 事务模板
     * @param idGenerator ID 生成器
     */
    public PlusAdminOperatorStore(
            AdminOperatorMapper operatorMapper,
            AdminOperatorRoleMapper operatorRoleMapper,
            AdminRoleMapper roleMapper,
            TransactionTemplate transactionTemplate,
            SnowflakeIdGenerator idGenerator) {
        this.operatorMapper = operatorMapper;
        this.operatorRoleMapper = operatorRoleMapper;
        this.roleMapper = roleMapper;
        this.transactionTemplate = transactionTemplate;
        this.idGenerator = idGenerator;
    }

    @Override
    public Optional<AdminOperatorRecord> findByLoginName(String loginName) {
        AdminOperatorEntity entity =
                operatorMapper.selectOne(AdminOperatorRows.query().eq(AdminOperatorEntity::getLoginName, loginName));
        return Optional.ofNullable(entity).map(AdminOperatorRows::toRecord);
    }

    @Override
    public Optional<AdminOperatorRecord> findById(long operatorId) {
        AdminOperatorEntity entity =
                operatorMapper.selectOne(AdminOperatorRows.query().eq(AdminOperatorEntity::getOperatorId, operatorId));
        return Optional.ofNullable(entity).map(AdminOperatorRows::toRecord);
    }

    @Override
    public boolean hasSuperAdmin() {
        Long count = operatorRoleMapper.selectCount(new LambdaQueryWrapper<AdminOperatorRoleEntity>()
                .eq(AdminOperatorRoleEntity::getRoleId, SUPER_ADMIN_ROLE_ID));
        return count != null && count > 0L;
    }

    @Override
    public long createOperator(String loginName, String passwordHash, String roleCode) {
        Long created = transactionTemplate.execute(status -> insertOperator(loginName, passwordHash, roleCode));
        if (created == null) {
            throw new IllegalStateException("admin operator create failed");
        }
        return created;
    }

    @Override
    public void recordLoginFailure(long operatorId, int failedCount, LocalDateTime lockedUntil) {
        operatorMapper.update(
                null,
                new LambdaUpdateWrapper<AdminOperatorEntity>()
                        .eq(AdminOperatorEntity::getOperatorId, operatorId)
                        .set(AdminOperatorEntity::getFailedCount, failedCount)
                        .set(AdminOperatorEntity::getLockedUntil, lockedUntil)
                        .set(AdminOperatorEntity::getUpdatedAt, AdminOperatorRows.nowUtc()));
    }

    @Override
    public void clearLoginFailure(long operatorId) {
        operatorMapper.update(
                null,
                new LambdaUpdateWrapper<AdminOperatorEntity>()
                        .eq(AdminOperatorEntity::getOperatorId, operatorId)
                        .set(AdminOperatorEntity::getFailedCount, 0)
                        .set(AdminOperatorEntity::getLockedUntil, null)
                        .set(AdminOperatorEntity::getUpdatedAt, AdminOperatorRows.nowUtc()));
    }

    @Override
    public void bumpTokenVersion(long operatorId) {
        AdminOperatorRecord current = findById(operatorId).orElseThrow();
        operatorMapper.update(
                null,
                new LambdaUpdateWrapper<AdminOperatorEntity>()
                        .eq(AdminOperatorEntity::getOperatorId, operatorId)
                        .set(AdminOperatorEntity::getTokenVersion, current.nextTokenVersion())
                        .set(AdminOperatorEntity::getUpdatedAt, AdminOperatorRows.nowUtc()));
    }

    @Override
    public void disableOperator(long operatorId) {
        operatorMapper.update(
                null,
                new LambdaUpdateWrapper<AdminOperatorEntity>()
                        .eq(AdminOperatorEntity::getOperatorId, operatorId)
                        .set(AdminOperatorEntity::getStatus, AdminAccountStatus.DISABLED.code())
                        .set(AdminOperatorEntity::getUpdatedAt, AdminOperatorRows.nowUtc()));
    }

    private long insertOperator(String loginName, String passwordHash, String roleCode) {
        AdminRoleEntity role = roleMapper.selectOne(new LambdaQueryWrapper<AdminRoleEntity>()
                .eq(AdminRoleEntity::getRoleCode, roleCode)
                .select(AdminRoleEntity::getRoleId, AdminRoleEntity::getRoleCode));
        long operatorId = idGenerator.nextId();
        operatorMapper.insert(
                AdminOperatorRows.newOperator(operatorId, loginName, passwordHash, AdminOperatorRows.nowUtc()));
        operatorRoleMapper.insert(AdminOperatorRows.newBinding(operatorId, role.getRoleId()));
        return operatorId;
    }
}
