package com.gameapi.user.config;

import com.gameapi.user.service.AdminUserQueryService;
import com.gameapi.user.service.LoginStore;
import com.gameapi.user.service.UserAdminQueryStore;
import com.gameapi.user.service.UserLoginRestrictionGuard;
import com.gameapi.user.service.UserProfileQueryStore;
import com.gameapi.user.service.UserRestrictionService;
import com.gameapi.user.service.UserRestrictionStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配后台用户查询与账号限制服务。 */
@Configuration
public class AdminUserServiceConfiguration {

    /**
     * 提供登录限制守卫。
     *
     * @param restrictionStore 限制存储
     * @return 守卫
     */
    @Bean
    public UserLoginRestrictionGuard userLoginRestrictionGuard(UserRestrictionStore restrictionStore) {
        return new UserLoginRestrictionGuard(restrictionStore);
    }

    /**
     * 提供账号限制服务。
     *
     * @param restrictionStore 限制存储
     * @return 限制服务
     */
    @Bean
    public UserRestrictionService userRestrictionService(UserRestrictionStore restrictionStore) {
        return new UserRestrictionService(restrictionStore);
    }

    /**
     * 提供后台用户查询服务。
     *
     * @param queryStore 列表存储
     * @param profileQueryStore 资料存储
     * @param restrictionStore 限制存储
     * @param loginStore 第三方绑定存储
     * @return 查询服务
     */
    @Bean
    public AdminUserQueryService adminUserQueryService(
            UserAdminQueryStore queryStore,
            UserProfileQueryStore profileQueryStore,
            UserRestrictionStore restrictionStore,
            LoginStore loginStore) {
        return new AdminUserQueryService(queryStore, profileQueryStore, restrictionStore, loginStore);
    }
}
