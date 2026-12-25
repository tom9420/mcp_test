package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 限制写入结果。 */
@Getter
@Builder
public class UserRestrictionSavedDTO {

    /** 是否视为成功。 */
    private final boolean success;

    /** 限制行是否发生变化。重复提交时为 false。 */
    private final boolean changed;

    /** 变更前摘要。 */
    private final String beforeValue;

    /** 变更后摘要。 */
    private final String afterValue;
}
