package com.gameapi.user.login.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserDeviceEntity;
import org.apache.ibatis.annotations.Mapper;

/** user_device 单表访问。 */
@Mapper
public interface UserDeviceMapper extends BaseMapper<UserDeviceEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
