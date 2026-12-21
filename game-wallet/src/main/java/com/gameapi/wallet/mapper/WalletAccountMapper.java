package com.gameapi.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.wallet.entity.WalletAccountEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Wallet account access. Dynamic table names rewrite wallet_account to wallet_xx.wallet_account.
 */
@Mapper
public interface WalletAccountMapper extends BaseMapper<WalletAccountEntity> {

    int upsertZeroAccount(@Param("userId") long userId, @Param("currency") String currency,
            @Param("status") int status, @Param("now") java.time.LocalDateTime now);

    WalletAccountEntity findByUserAndCurrency(@Param("userId") long userId, @Param("currency") String currency);
}
