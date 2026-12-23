package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 当前有效验证码记录。只保存哈希。 */
@Getter
@Builder
public class VerifyCodeRecordDTO {

    /** 发码请求号。 */
    private final String codeRequestId;

    /** 验证码哈希。 */
    private final String codeHash;

    /** 已累计错误次数。 */
    private final int failCount;

    /** 场景名。 */
    private final String scene;

    /** 规范化目标。 */
    private final String targetKey;
}
