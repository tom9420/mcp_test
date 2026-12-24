package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 设密或找回结果。 */
@Getter
@Builder
public class PasswordSetResultDTO {

    /** 是否已设置密码。 */
    private final boolean passwordSet;

    /** 是否为找回成功。 */
    private final boolean resetResult;
}
