package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.AdminAuditLogEntity;
import org.apache.ibatis.annotations.Mapper;

/** admin_audit_log 单表访问。 */
@Mapper
public interface AdminAuditLogMapper extends BaseMapper<AdminAuditLogEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
