package com.gameapi.user.oauth;

import com.gameapi.user.service.OauthLoginFaults;

/** 用 Facebook debug_token 核验访问令牌归属本应用。 */
final class FacebookTokenInspector {

    private static final String DEBUG_TOKEN = "https://graph.facebook.com/debug_token?input_token=";

    private FacebookTokenInspector() {
        // 禁止实例化。
    }

    /**
     * 校验令牌有效且 app_id 等于本应用。
     *
     * @param httpSupport 出站 HTTP
     * @param accessToken 用户访问令牌
     * @param appId 本应用 ID
     * @param appSecret 本应用密钥
     */
    static void requireOwned(OauthHttpSupport httpSupport, String accessToken, String appId, String appSecret) {
        String appToken = appId + "|" + appSecret;
        String body = httpSupport.get(DEBUG_TOKEN + OauthHttpSupport.encode(accessToken) + "&access_token="
                + OauthHttpSupport.encode(appToken));
        requireOwnedBody(body, appId);
    }

    /**
     * 校验 debug_token 响应归属本应用。
     *
     * @param body debug_token 响应
     * @param appId 本应用 ID
     */
    static void requireOwnedBody(String body, String appId) {
        if (!OauthJsonSupport.flag(body, "is_valid")) {
            throw OauthLoginFaults.oauthInvalid();
        }
        String tokenApp = OauthJsonSupport.scalar(body, "app_id");
        if (tokenApp == null || !tokenApp.equals(appId)) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }
}
