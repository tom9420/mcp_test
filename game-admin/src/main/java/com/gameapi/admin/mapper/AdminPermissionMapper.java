package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.AdminPermissionEntity;
import org.apache.ibatis.annotations.Mapper;

/** admin_permission 单表访问。 */
@Mapper
public interface AdminPermissionMapper extends BaseMapper<AdminPermissionEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
