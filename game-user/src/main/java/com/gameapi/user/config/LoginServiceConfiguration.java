package com.gameapi.user.config;

import com.gameapi.user.service.AccessTokenService;
import com.gameapi.user.service.CodeLoginService;
import com.gameapi.user.service.EmailPasswordSetService;
import com.gameapi.user.service.LoginSessionService;
import com.gameapi.user.service.LoginStore;
import com.gameapi.user.service.OauthAuthCodeStore;
import com.gameapi.user.service.OauthIdentityVerifier;
import com.gameapi.user.service.OauthLoginService;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.PasswordLoginService;
import com.gameapi.user.service.PasswordProofStore;
import com.gameapi.user.service.PhoneBindService;
import com.gameapi.user.service.PostLoginCheckService;
import com.gameapi.user.service.UserLoginAccountStore;
import com.gameapi.user.service.UserLoginRestrictionGuard;
import com.gameapi.user.service.UserProfileQueryService;
import com.gameapi.user.service.UserProfileQueryStore;
import com.gameapi.user.service.UserStore;
import com.gameapi.user.service.VerifyCodeHasher;
import com.gameapi.user.service.VerifyCodeStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配四种登录服务。 */
@Configuration
public class LoginServiceConfiguration {

    /**
     * 提供登录会话服务。
     *
     * @param userStore 用户存储
     * @param loginAccountStore 登录身份存储
     * @param loginStore 登录存储
     * @param accessTokenService Token 服务
     * @param loginRestrictionGuard 登录限制守卫
     * @return 登录会话服务
     */
    @Bean
    public LoginSessionService loginSessionService(
            UserStore userStore,
            UserLoginAccountStore loginAccountStore,
            LoginStore loginStore,
            AccessTokenService accessTokenService,
            UserLoginRestrictionGuard loginRestrictionGuard) {
        return new LoginSessionService(
                userStore, loginAccountStore, loginStore, accessTokenService, loginRestrictionGuard);
    }

    /**
     * 提供验证码登录服务。
     *
     * @param loginAccountStore 登录身份存储
     * @param verifyCodeStore 验证码存储
     * @param verifyCodeHasher 令牌哈希器
     * @param loginSessionService 登录会话
     * @return 验证码登录服务
     */
    @Bean
    public CodeLoginService codeLoginService(
            UserLoginAccountStore loginAccountStore,
            VerifyCodeStore verifyCodeStore,
            VerifyCodeHasher verifyCodeHasher,
            LoginSessionService loginSessionService) {
        return new CodeLoginService(loginAccountStore, verifyCodeStore, verifyCodeHasher, loginSessionService);
    }

    /**
     * 提供邮箱密码登录服务。
     *
     * @param userStore 用户存储
     * @param loginAccountStore 登录身份存储
     * @param loginStore 登录存储
     * @param passwordHasher 密码哈希器
     * @param loginSessionService 登录会话
     * @return 密码登录服务
     */
    @Bean
    public PasswordLoginService passwordLoginService(
            UserStore userStore,
            UserLoginAccountStore loginAccountStore,
            LoginStore loginStore,
            PasswordHasher passwordHasher,
            LoginSessionService loginSessionService) {
        return new PasswordLoginService(userStore, loginAccountStore, loginStore, passwordHasher, loginSessionService);
    }

    /**
     * 提供第三方登录服务。
     *
     * @param loginStore 登录存储
     * @param oauthIdentityVerifier 第三方校验器
     * @param loginSessionService 登录会话
     * @param oauthAuthCodeStore 授权码一次性消费存储
     * @param verifyCodeHasher 授权码哈希器
     * @return 第三方登录服务
     */
    @Bean
    public OauthLoginService oauthLoginService(
            LoginStore loginStore,
            OauthIdentityVerifier oauthIdentityVerifier,
            LoginSessionService loginSessionService,
            OauthAuthCodeStore oauthAuthCodeStore,
            VerifyCodeHasher verifyCodeHasher) {
        return new OauthLoginService(
                loginStore, oauthIdentityVerifier, loginSessionService, oauthAuthCodeStore, verifyCodeHasher);
    }

    /**
     * 提供绑定手机号服务。
     *
     * @param loginAccountStore 登录身份存储
     * @param verifyCodeStore 验证码存储
     * @param verifyCodeHasher 令牌哈希器
     * @return 绑定服务
     */
    @Bean
    public PhoneBindService phoneBindService(
            UserLoginAccountStore loginAccountStore,
            VerifyCodeStore verifyCodeStore,
            VerifyCodeHasher verifyCodeHasher) {
        return new PhoneBindService(loginAccountStore, verifyCodeStore, verifyCodeHasher);
    }

    /**
     * 提供登录后弹窗判断服务。
     *
     * @param loginAccountStore 登录身份存储
     * @return 弹窗判断服务
     */
    @Bean
    public PostLoginCheckService postLoginCheckService(UserLoginAccountStore loginAccountStore) {
        return new PostLoginCheckService(loginAccountStore);
    }

    /**
     * 提供个人中心资料查询服务。
     *
     * @param profileQueryStore 资料存储
     * @param loginStore 第三方绑定存储
     * @return 资料查询服务
     */
    @Bean
    public UserProfileQueryService userProfileQueryService(
            UserProfileQueryStore profileQueryStore, LoginStore loginStore) {
        return new UserProfileQueryService(profileQueryStore, loginStore);
    }

    /**
     * 提供设置或找回邮箱密码服务。
     *
     * @param loginAccountStore 登录身份存储
     * @param proofStore 设密证明材料
     * @param verifyCodeHasher 验证码哈希器
     * @param passwordHasher 密码哈希器
     * @param loginStore 登录存储
     * @return 设密服务
     */
    @Bean
    public EmailPasswordSetService emailPasswordSetService(
            UserLoginAccountStore loginAccountStore,
            PasswordProofStore proofStore,
            VerifyCodeHasher verifyCodeHasher,
            PasswordHasher passwordHasher,
            LoginStore loginStore) {
        return new EmailPasswordSetService(loginAccountStore, proofStore, verifyCodeHasher, passwordHasher, loginStore);
    }
}
