package com.gameapi.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserCredentialEntity;
import org.apache.ibatis.annotations.Mapper;

/** user_credential 单表访问。 */
@Mapper
public interface UserCredentialMapper extends BaseMapper<UserCredentialEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
