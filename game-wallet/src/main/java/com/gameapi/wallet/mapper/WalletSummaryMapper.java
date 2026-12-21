package com.gameapi.wallet.mapper;

import com.gameapi.wallet.WalletSummaryRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Complex wallet summary read. SQL lives in XML and never uses ${}.
 */
@Mapper
public interface WalletSummaryMapper {

    WalletSummaryRow loadSummary(@Param("userId") long userId, @Param("gc") String gc, @Param("sc") String sc);
}
