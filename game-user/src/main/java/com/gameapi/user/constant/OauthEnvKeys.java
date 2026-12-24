package com.gameapi.user.constant;

/** 第三方登录凭据环境变量名。值只从环境读取，不进仓库。 */
public final class OauthEnvKeys {

    /** Google 客户端 ID。 */
    public static final String GOOGLE_CLIENT_ID = "GAME_OAUTH_GOOGLE_CLIENT_ID";

    /** Google 客户端密钥。 */
    public static final String GOOGLE_CLIENT_SECRET = "GAME_OAUTH_GOOGLE_CLIENT_SECRET";

    /** Google 授权码回调。 */
    public static final String GOOGLE_REDIRECT_URI = "GAME_OAUTH_GOOGLE_REDIRECT_URI";

    /** Facebook 应用 ID。 */
    public static final String FACEBOOK_APP_ID = "GAME_OAUTH_FACEBOOK_APP_ID";

    /** Facebook 应用密钥。 */
    public static final String FACEBOOK_APP_SECRET = "GAME_OAUTH_FACEBOOK_APP_SECRET";

    /** Facebook 授权码回调。 */
    public static final String FACEBOOK_REDIRECT_URI = "GAME_OAUTH_FACEBOOK_REDIRECT_URI";

    /** X 客户端 ID。 */
    public static final String X_CLIENT_ID = "GAME_OAUTH_X_CLIENT_ID";

    /** X 客户端密钥。 */
    public static final String X_CLIENT_SECRET = "GAME_OAUTH_X_CLIENT_SECRET";

    /** X 授权码回调。 */
    public static final String X_REDIRECT_URI = "GAME_OAUTH_X_REDIRECT_URI";

    /** TikTok 客户端 Key。 */
    public static final String TIKTOK_CLIENT_KEY = "GAME_OAUTH_TIKTOK_CLIENT_KEY";

    /** TikTok 客户端密钥。 */
    public static final String TIKTOK_CLIENT_SECRET = "GAME_OAUTH_TIKTOK_CLIENT_SECRET";

    /** TikTok 授权码回调。 */
    public static final String TIKTOK_REDIRECT_URI = "GAME_OAUTH_TIKTOK_REDIRECT_URI";

    /** Apple 客户端 ID。 */
    public static final String APPLE_CLIENT_ID = "GAME_OAUTH_APPLE_CLIENT_ID";

    /** Apple Team ID。 */
    public static final String APPLE_TEAM_ID = "GAME_OAUTH_APPLE_TEAM_ID";

    /** Apple Key ID。 */
    public static final String APPLE_KEY_ID = "GAME_OAUTH_APPLE_KEY_ID";

    /** Apple 私钥。 */
    public static final String APPLE_PRIVATE_KEY = "GAME_OAUTH_APPLE_PRIVATE_KEY";

    /** Apple 授权码回调。 */
    public static final String APPLE_REDIRECT_URI = "GAME_OAUTH_APPLE_REDIRECT_URI";

    /** 出站校验超时秒数。 */
    public static final int HTTP_TIMEOUT_SECONDS = 5;

    /** 访问令牌 JSON 字段。 */
    public static final String ACCESS_TOKEN_FIELD = "access_token";

    /** 身份令牌 JSON 字段。 */
    public static final String ID_TOKEN_FIELD = "id_token";

    /** 授权码换票表单前缀。 */
    public static final String AUTH_CODE_FORM_PREFIX = "grant_type=authorization_code&code=";

    /** 换票表单回调字段。 */
    public static final String REDIRECT_URI_FORM = "&redirect_uri=";

    /** 换票表单客户端 ID 字段。 */
    public static final String CLIENT_ID_FORM = "&client_id=";

    /** TikTok 换票表单客户端 Key 字段。 */
    public static final String CLIENT_KEY_FORM = "&client_key=";

    /** 换票表单客户端密钥字段。 */
    public static final String CLIENT_SECRET_FORM = "&client_secret=";

    /** 换票表单 PKCE 校验字段。 */
    public static final String CODE_VERIFIER_FORM = "&code_verifier=";

    /** 授权码与 state 一次性消费键前缀。 */
    public static final String AUTH_CODE_KEY_PREFIX = "game:auth:oauth:";

    /** 授权码与 state 一次性消费 TTL 秒数。 */
    public static final int AUTH_CODE_TTL_SECONDS = 600;

    private OauthEnvKeys() {
        // 禁止实例化。
    }

    /**
     * 判断环境变量值是否缺失。
     *
     * @param value 环境变量值
     * @return 缺失时返回 true
     */
    public static boolean missing(String value) {
        return value == null || value.isBlank();
    }
}
