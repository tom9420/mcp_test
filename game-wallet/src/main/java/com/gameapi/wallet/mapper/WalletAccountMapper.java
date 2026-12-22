package com.gameapi.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.wallet.model.dto.WalletAccountKey;
import com.gameapi.wallet.model.dto.WalletAccountLockRow;
import com.gameapi.wallet.model.dto.WalletAccountMutation;
import com.gameapi.wallet.model.entity.WalletAccountEntity;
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
     * 按用户与币种锁定账户行。
     *
     * @param key 账户定位
     * @return 账户行，不存在时为 null
     */
    WalletAccountLockRow lockAccount(WalletAccountKey key);

    /**
     * 按用户与币种读取账户行，不加锁。
     *
     * @param key 账户定位
     * @return 账户行，不存在时为 null
     */
    WalletAccountLockRow findAccount(WalletAccountKey key);

    /**
     * 增加可用余额。
     *
     * @param mutation 更新参数
     * @return 影响行数
     */
    int creditAvailable(WalletAccountMutation mutation);

    /**
     * 扣减可用余额，余额不足时影响行数为 0。
     *
     * @param mutation 更新参数
     * @return 影响行数
     */
    int debitAvailable(WalletAccountMutation mutation);

    /**
     * 将可用 SC 转入冻结。
     *
     * @param mutation 更新参数
     * @return 影响行数
     */
    int holdAvailable(WalletAccountMutation mutation);

    /**
     * 将冻结 SC 退回可用。
     *
     * @param mutation 更新参数
     * @return 影响行数
     */
    int releaseFrozen(WalletAccountMutation mutation);
}
