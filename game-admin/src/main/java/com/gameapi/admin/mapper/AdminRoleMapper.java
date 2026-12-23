package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.AdminRoleEntity;
import org.apache.ibatis.annotations.Mapper;

/** admin_role 单表访问。 */
@Mapper
public interface AdminRoleMapper extends BaseMapper<AdminRoleEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
