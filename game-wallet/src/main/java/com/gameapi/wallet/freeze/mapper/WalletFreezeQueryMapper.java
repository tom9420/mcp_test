package com.gameapi.wallet.freeze.mapper;

import com.gameapi.wallet.model.dto.WalletFreezeQueryDTO;
import com.gameapi.wallet.model.dto.WalletFreezeRowDTO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 按用户分片只读冻结与解冻成功记录。 */
@Mapper
public interface WalletFreezeQueryMapper {

    /**
     * 分页读取时间窗内的冻结与解冻成功记录。
     *
     * @param query 查询条件，含偏移与条数
     * @return 当前页记录
     */
    List<WalletFreezeRowDTO> listHoldRelease(WalletFreezeQueryDTO query);

    /**
     * 统计时间窗内符合过滤条件的冻结与解冻成功记录。
     *
     * @param query 查询条件
     * @return 条数
     */
    long countHoldRelease(WalletFreezeQueryDTO query);
}
