package com.gameapi.user.service;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;

/** 按通道与目标读取当前验证码。与 {@link VerifyCodeStore} 分开，避免接口方法数超限。 */
public interface VerifyCodeCurrentStore {

    /**
     * 按通道与规范化目标读取当前验证码。
     *
     * @param channel 通道
     * @param targetKey 规范化目标
     * @return 记录，不存在时返回 null
     */
    VerifyCodeRecordDTO findCurrent(VerifyCodeChannel channel, String targetKey);
}
