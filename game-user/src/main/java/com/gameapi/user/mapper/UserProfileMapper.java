package com.gameapi.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.entity.UserProfileEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * Single-table access for user_profile.
 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfileEntity> {
}
