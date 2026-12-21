package com.gameapi.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.entity.UserCredentialEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * Single-table access for user_credential.
 */
@Mapper
public interface UserCredentialMapper extends BaseMapper<UserCredentialEntity> {
}
