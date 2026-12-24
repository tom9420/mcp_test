package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 设置或找回邮箱密码响应。 */
@Getter
@Builder
public class EmailPasswordSetVO {

    /** 是否已设置密码。 */
    private final boolean passwordSet;

    /** 是否为找回成功。 */
    private final boolean resetResult;
}
