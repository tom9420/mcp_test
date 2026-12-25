package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.WalletExceptionEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** wallet_exception 单表访问。 */
@Mapper
public interface WalletExceptionMapper extends BaseMapper<WalletExceptionEntity> {

    /**
     * 按主键锁定一行异常。
     *
     * @param exceptionId 异常单号
     * @return 异常行
     */
    @Select("SELECT exception_id, user_id, currency, exception_type, status, detail, created_at, updated_at"
            + " FROM wallet_exception WHERE exception_id = #{exceptionId} FOR UPDATE")
    WalletExceptionEntity lockById(@Param("exceptionId") long exceptionId);
}
