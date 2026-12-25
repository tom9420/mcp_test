package com.gameapi.user.enums;

/** 后台展示的账户汇总状态。 */
public enum AdminUserAccountStatus {
    /** 无有效限制。 */
    NORMAL,
    /** 存在有效登录限制。 */
    LOGIN_RESTRICTED,
    /** 存在其他有效限制。 */
    RESTRICTED
}
