package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.AdminAuditRecord;

/** 后台审计写入。 */
public interface AdminAuditStore {

    /**
     * 写入审计。
     *
     * @param record 审计记录
     * @return 审计 ID
     */
    long insertAudit(AdminAuditRecord record);
}
