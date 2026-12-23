package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.AuthConfigEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** auth_config 单表访问。 */
@Mapper
public interface AuthConfigMapper extends BaseMapper<AuthConfigEntity> {

    /**
     * 按主键锁定一行配置。
     *
     * @param configKey 配置键
     * @return 配置行
     */
    @Select("SELECT config_key, config_value, value_type, readonly_flag, config_version, updated_at"
            + " FROM auth_config WHERE config_key = #{configKey} FOR UPDATE")
    AuthConfigEntity lockByKey(@Param("configKey") String configKey);
}
