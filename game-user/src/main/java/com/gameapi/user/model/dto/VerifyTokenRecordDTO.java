package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 已签发的校验令牌记录。本任务只写入未使用状态。 */
@Getter
@Builder
public class VerifyTokenRecordDTO {

    /** 场景名。 */
    private final String scene;

    /** 规范化目标。 */
    private final String targetKey;

    /** 是否已消费。 */
    private final boolean used;
}
