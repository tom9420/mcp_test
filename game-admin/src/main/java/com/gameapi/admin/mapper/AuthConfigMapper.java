package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.AuthConfigEntity;
import org.apache.ibatis.annotations.Mapper;

/** auth_config 单表访问。 */
@Mapper
public interface AuthConfigMapper extends BaseMapper<AuthConfigEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
