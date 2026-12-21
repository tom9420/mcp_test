package com.gameapi.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.wallet.entity.WalletAccountEntity;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 钱包账户访问。动态表名会把 wallet_account 改写为 wallet_xx.wallet_account。 */
@Mapper
public interface WalletAccountMapper extends BaseMapper<WalletAccountEntity> {

    /**
     * 若不存在则写入零余额账户。
     *
     * @param userId 用户 ID
     * @param currency 币种代码
     * @param status 账户状态
     * @param now 当前 UTC 时间
     * @return 影响行数
     */
    int upsertZeroAccount(
            @Param("userId") long userId,
            @Param("currency") String currency,
            @Param("status") int status,
            @Param("now") LocalDateTime now);

    /**
     * 按用户与币种查询账户。
     *
     * @param userId 用户 ID
     * @param currency 币种代码
     * @return 账户行
     */
    WalletAccountEntity findByUserAndCurrency(@Param("userId") long userId, @Param("currency") String currency);
}
