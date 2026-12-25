package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.constant.WalletAdminLimits;
import com.gameapi.admin.model.entity.WalletConfigEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** wallet_config 单表访问。 */
@Mapper
public interface WalletConfigMapper extends BaseMapper<WalletConfigEntity> {

    /**
     * 按主键锁定一行配置。
     *
     * @param configKey 配置键
     * @return 配置行
     */
    @Select("SELECT " + WalletAdminLimits.CONFIG_LOCK_COLUMNS
            + " FROM wallet_config WHERE config_key = #{configKey} FOR UPDATE")
    WalletConfigEntity lockByKey(@Param("configKey") String configKey);
}
