package com.gameapi.user.service;

import com.gameapi.user.model.dto.VerifyCodeLimitSnapshotDTO;

/** 读取当前已发布的验证码频控与开关。 */
public interface VerifyCodeLimitSource {

    /**
     * 读取已发布快照。
     *
     * @param platform 客户端平台
     * @return 频控快照
     */
    VerifyCodeLimitSnapshotDTO current(String platform);
}
