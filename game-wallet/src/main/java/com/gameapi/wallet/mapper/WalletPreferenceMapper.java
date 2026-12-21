package com.gameapi.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.wallet.entity.WalletPreferenceEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Wallet preference access. Dynamic table names rewrite wallet_preference.
 */
@Mapper
public interface WalletPreferenceMapper extends BaseMapper<WalletPreferenceEntity> {

    int upsertDefaultPreference(@Param("userId") long userId, @Param("currency") String currency,
            @Param("now") java.time.LocalDateTime now);

    int updateCurrency(@Param("userId") long userId, @Param("currency") String currency,
            @Param("now") java.time.LocalDateTime now);
}
