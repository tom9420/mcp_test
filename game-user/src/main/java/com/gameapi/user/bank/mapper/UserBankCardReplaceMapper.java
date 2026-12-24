package com.gameapi.user.bank.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserBankCardReplaceEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** user_bank_card_replace 单表访问。 */
@Mapper
public interface UserBankCardReplaceMapper extends BaseMapper<UserBankCardReplaceEntity> {

    /**
     * 按待审用户唯一键读取当前审核中申请。
     *
     * @param userId 用户 ID
     * @return 申请行，不存在时返回 null
     */
    @Select("SELECT replace_id, user_id, bank_card_id, status "
            + "FROM user_bank_card_replace WHERE pending_user_id = #{userId}")
    UserBankCardReplaceEntity findPendingByUserId(@Param("userId") long userId);
}
