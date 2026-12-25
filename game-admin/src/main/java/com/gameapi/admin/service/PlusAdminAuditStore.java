package com.gameapi.admin.service;

import com.gameapi.admin.mapper.AdminAuditLogMapper;
import com.gameapi.admin.model.dto.AdminAuditRecord;
import com.gameapi.admin.model.entity.AdminAuditLogEntity;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.service.SnowflakeIdGenerator;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** 通过 MyBatis-Plus 写入后台审计。 */
public final class PlusAdminAuditStore implements AdminAuditStore {

    private final AdminAuditLogMapper auditLogMapper;
    private final SnowflakeIdGenerator idGenerator;

    /**
     * 构造审计存储。
     *
     * @param auditLogMapper 审计 Mapper
     * @param idGenerator ID 生成器
     */
    public PlusAdminAuditStore(AdminAuditLogMapper auditLogMapper, SnowflakeIdGenerator idGenerator) {
        this.auditLogMapper = auditLogMapper;
        this.idGenerator = idGenerator;
    }

    @Override
    public long insertAudit(AdminAuditRecord record) {
        AdminAuditLogEntity entity = new AdminAuditLogEntity();
        long auditId = idGenerator.nextId();
        entity.setAuditId(auditId);
        entity.setOperatorId(record.getOperatorId());
        entity.setAction(record.getAction());
        entity.setReason(record.getReason());
        entity.setBeforeValue(record.getBeforeValue());
        entity.setAfterValue(record.getAfterValue());
        entity.setCreatedAt(LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC));
        auditLogMapper.insert(entity);
        return auditId;
    }
}
