package com.gameapi.user.service;

import com.gameapi.user.enums.UserRestrictionType;

/** 有效 LOGIN 限制拦截登录与后续 C 端 Token。 */
public final class UserLoginRestrictionGuard {

    private final UserRestrictionStore restrictionStore;

    /**
     * 构造登录限制守卫。
     *
     * @param restrictionStore 限制存储
     */
    public UserLoginRestrictionGuard(UserRestrictionStore restrictionStore) {
        this.restrictionStore = restrictionStore;
    }

    /**
     * 存在有效登录限制时拒绝。
     *
     * @param userId 用户 ID
     */
    public void requireLoginAllowed(long userId) {
        if (restrictionStore.hasActive(userId, UserRestrictionType.LOGIN)) {
            throw LoginFaults.accountDisabled();
        }
    }
}
