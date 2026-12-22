package com.gameapi.wallet.mapper;

import com.gameapi.wallet.model.dto.WalletSummaryRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 钱包摘要复杂查询。SQL 写在 XML 中，禁止使用 ${}。 */
@Mapper
public interface WalletSummaryMapper {

    /**
     * 读取钱包摘要投影。
     *
     * @param userId 用户 ID
     * @param gc GC 币种代码
     * @param sc SC 币种代码
     * @return 摘要投影
     */
    WalletSummaryRow loadSummary(@Param("userId") long userId, @Param("gc") String gc, @Param("sc") String sc);
}
