package com.gameapi.user.constant;

/** 个人中心只读展示的占位值。 */
public final class ProfileLimits {

    /** VIP 模块未接入时的只读等级。 */
    public static final int VIP_LEVEL_PLACEHOLDER = 0;

    /** 绑定方式列表的初始容量：手机、邮箱与第三方提供方。 */
    public static final int BOUND_METHOD_CAPACITY = 7;

    private ProfileLimits() {
        // 禁止实例化。
    }
}
