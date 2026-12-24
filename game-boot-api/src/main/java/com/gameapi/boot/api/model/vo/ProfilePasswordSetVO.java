package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 个人中心设置密码响应。 */
@Getter
@Builder
public class ProfilePasswordSetVO {

    /** 是否成功。 */
    private final boolean success;

    /** 是否已设置密码。 */
    private final boolean passwordSet;
}
