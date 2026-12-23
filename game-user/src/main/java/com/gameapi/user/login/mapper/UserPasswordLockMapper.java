package com.gameapi.user.login.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserPasswordLockEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** user_password_lock 单表访问。锁定更新前按主键加行锁。 */
@Mapper
public interface UserPasswordLockMapper extends BaseMapper<UserPasswordLockEntity> {

    /**
     * 按用户主键锁定当前锁定行。
     *
     * @param userId 用户 ID
     * @return 锁定行，不存在时返回 null
     */
    @Select("SELECT user_id, fail_count, locked_until, utc_day, unlock_cycle_count, updated_at "
            + "FROM user_password_lock WHERE user_id = #{userId} FOR UPDATE")
    UserPasswordLockEntity lockByUserId(@Param("userId") long userId);
}
