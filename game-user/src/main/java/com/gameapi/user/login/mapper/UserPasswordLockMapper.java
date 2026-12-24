package com.gameapi.user.login.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserPasswordLockEntity;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Insert;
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

    /**
     * 并发首次写入锁定行。已存在时忽略。
     *
     * @param userId 用户 ID
     * @param utcDay UTC+0 自然日
     * @param updatedAt 更新时间
     * @return 插入行数
     */
    @Insert("INSERT IGNORE INTO user_password_lock "
            + "(user_id, fail_count, locked_until, utc_day, unlock_cycle_count, updated_at) "
            + "VALUES (#{userId}, 0, NULL, #{utcDay}, 0, #{updatedAt})")
    int insertIgnore(
            @Param("userId") long userId,
            @Param("utcDay") LocalDate utcDay,
            @Param("updatedAt") LocalDateTime updatedAt);
}
