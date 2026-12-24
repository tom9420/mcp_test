package com.gameapi.user.login.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserOauthBindingEntity;
import org.apache.ibatis.annotations.Mapper;

/** user_oauth_binding 单表访问。 */
@Mapper
public interface UserOauthBindingMapper extends BaseMapper<UserOauthBindingEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
