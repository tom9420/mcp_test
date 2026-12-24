package com.gameapi.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserAccountEntity;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** user_account 单表访问。绑定更新前按主键加行锁。 */
@Mapper
public interface UserAccountMapper extends BaseMapper<UserAccountEntity> {

    /**
     * 按用户主键锁定当前账户行。
     *
     * @param userId 用户 ID
     * @return 账户行，不存在时返回 null
     */
    @Select("SELECT user_id, status, country_code, phone, email, register_method "
            + "FROM user_account WHERE user_id = #{userId} FOR UPDATE")
    UserAccountEntity lockByUserId(@Param("userId") long userId);

    /**
     * 首次绑定手机号。已有手机号时更新 0 行。
     *
     * @param userId 用户 ID
     * @param countryCode 规范化国家码
     * @param phone 规范化手机号
     * @param updatedAt 更新时间
     * @return 更新行数
     */
    @Update("UPDATE user_account SET country_code = #{countryCode}, phone = #{phone}, updated_at = #{updatedAt} "
            + "WHERE user_id = #{userId} AND phone IS NULL")
    int bindPhoneIfUnbound(
            @Param("userId") long userId,
            @Param("countryCode") String countryCode,
            @Param("phone") String phone,
            @Param("updatedAt") LocalDateTime updatedAt);
}
