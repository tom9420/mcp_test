package com.gameapi.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.wallet.model.entity.WalletPreferenceEntity;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 钱包偏好访问。动态表名会改写 wallet_preference。 */
@Mapper
public interface WalletPreferenceMapper extends BaseMapper<WalletPreferenceEntity> {

    /**
     * 若不存在则写入默认偏好。
     *
     * @param userId 用户 ID
     * @param currency 默认币种代码
     * @param now 当前 UTC 时间
     * @return 影响行数
     */
    int upsertDefaultPreference(
            @Param("userId") long userId, @Param("currency") String currency, @Param("now") LocalDateTime now);

    /**
     * 更新展示币种。
     *
     * @param userId 用户 ID
     * @param currency 目标币种代码
     * @param now 当前 UTC 时间
     * @return 影响行数
     */
    int updateCurrency(
            @Param("userId") long userId, @Param("currency") String currency, @Param("now") LocalDateTime now);
}
