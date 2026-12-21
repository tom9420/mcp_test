package com.gameapi.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.entity.UserAccountEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * Single-table access for user_account.
 */
@Mapper
public interface UserAccountMapper extends BaseMapper<UserAccountEntity> {
}
