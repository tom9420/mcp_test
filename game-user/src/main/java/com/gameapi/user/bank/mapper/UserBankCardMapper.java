package com.gameapi.user.bank.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserBankCardEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** user_bank_card 单表访问。查询不选出密文列。 */
@Mapper
public interface UserBankCardMapper extends BaseMapper<UserBankCardEntity> {

    /**
     * 按用户唯一键读取展示列。
     *
     * @param userId 用户 ID
     * @return 展示行，不存在时返回 null
     */
    @Select("SELECT bank_card_id, user_id, holder_masked, bank_name, routing_last4, account_last4 "
            + "FROM user_bank_card WHERE user_id = #{userId}")
    UserBankCardEntity findViewByUserId(@Param("userId") long userId);

    /**
     * 按用户唯一键锁定当前卡。
     *
     * @param userId 用户 ID
     * @return 卡行，不存在时返回 null
     */
    @Select("SELECT bank_card_id, user_id FROM user_bank_card WHERE user_id = #{userId} FOR UPDATE")
    UserBankCardEntity lockByUserId(@Param("userId") long userId);
}
