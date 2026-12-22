package com.gameapi.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.wallet.model.dto.WalletIdempotentLookup;
import com.gameapi.wallet.model.dto.WalletIdempotentSuccess;
import com.gameapi.wallet.model.dto.WalletReleaseSumQuery;
import com.gameapi.wallet.model.entity.WalletIdempotentEntity;
import com.gameapi.wallet.model.entity.WalletPreferenceEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 钱包偏好与幂等单访问。动态表名会改写对应逻辑表。 */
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

    /**
     * 插入幂等单。
     *
     * @param row 幂等单
     * @return 影响行数
     */
    int insertIdempotent(WalletIdempotentEntity row);

    /**
     * 按用户与幂等键读取。
     *
     * @param lookup 定位条件
     * @return 幂等单
     */
    WalletIdempotentEntity findIdempotentByUserAndKey(WalletIdempotentLookup lookup);

    /**
     * 按幂等键读取，用于发现跨用户冲突。
     *
     * @param idemKey 幂等键
     * @return 匹配行
     */
    List<WalletIdempotentEntity> findIdempotentByKey(@Param("idemKey") String idemKey);

    /**
     * 按主键读取幂等单。
     *
     * @param id 幂等单 ID
     * @return 幂等单
     */
    WalletIdempotentEntity findIdempotentById(@Param("id") long id);

    /**
     * 将幂等单标为成功。
     *
     * @param success 成功结果
     * @return 影响行数
     */
    int markIdempotentSuccess(WalletIdempotentSuccess success);

    /**
     * 汇总某 hold 已成功释放的金额。
     *
     * @param query 汇总条件
     * @return 已释放最小单位合计
     */
    Long sumReleasedAmount(WalletReleaseSumQuery query);
}
