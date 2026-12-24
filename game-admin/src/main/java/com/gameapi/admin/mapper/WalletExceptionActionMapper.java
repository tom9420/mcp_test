package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.WalletExceptionActionEntity;
import org.apache.ibatis.annotations.Mapper;

/** wallet_exception_action 单表访问。 */
@Mapper
public interface WalletExceptionActionMapper extends BaseMapper<WalletExceptionActionEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
