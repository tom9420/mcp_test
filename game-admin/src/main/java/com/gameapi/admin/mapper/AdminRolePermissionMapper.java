package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.AdminRolePermissionEntity;
import org.apache.ibatis.annotations.Mapper;

/** admin_role_permission 单表访问。 */
@Mapper
public interface AdminRolePermissionMapper extends BaseMapper<AdminRolePermissionEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
