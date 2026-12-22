package com.gameapi.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserProfileEntity;
import org.apache.ibatis.annotations.Mapper;

/** user_profile 单表访问。 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfileEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
