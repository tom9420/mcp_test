package com.gameapi.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserAccountEntity;
import org.apache.ibatis.annotations.Mapper;

/** user_account 单表访问。 */
@Mapper
public interface UserAccountMapper extends BaseMapper<UserAccountEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
