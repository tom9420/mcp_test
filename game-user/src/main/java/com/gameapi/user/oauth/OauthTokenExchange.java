package com.gameapi.user.oauth;

import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.model.dto.OauthExchangeSpecDTO;
import com.gameapi.user.model.dto.OauthVerifyCommandDTO;
import com.gameapi.user.service.OauthLoginFaults;

/** 第三方授权码换票与客户端直传令牌选择。 */
final class OauthTokenExchange {

    private OauthTokenExchange() {
        // 禁止实例化。
    }

    static String tokenOrExchange(
            OauthHttpSupport httpSupport, OauthVerifyCommandDTO command, OauthExchangeSpecDTO spec) {
        if (command.getToken() != null && !command.getToken().isBlank()) {
            return command.getToken().trim();
        }
        return exchange(httpSupport, command, spec);
    }

    static String exchangeOnly(OauthHttpSupport httpSupport, OauthVerifyCommandDTO command, OauthExchangeSpecDTO spec) {
        if (command.getAuthCode() == null || command.getAuthCode().isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return exchange(httpSupport, command, spec);
    }

    static String exchange(OauthHttpSupport httpSupport, OauthVerifyCommandDTO command, OauthExchangeSpecDTO spec) {
        String redirect = OauthHttpSupport.requireEnv(spec.getRedirectKey());
        String secret = OauthHttpSupport.requireEnv(spec.getSecretKey());
        String form = OauthEnvKeys.AUTH_CODE_FORM_PREFIX
                + OauthHttpSupport.encode(command.getAuthCode())
                + clientForm(spec)
                + OauthHttpSupport.encode(spec.getClientId())
                + OauthEnvKeys.CLIENT_SECRET_FORM
                + OauthHttpSupport.encode(secret)
                + OauthEnvKeys.REDIRECT_URI_FORM
                + OauthHttpSupport.encode(redirect)
                + verifierForm(command.getCodeVerifier());
        return requireToken(httpSupport.postForm(spec.getTokenUrl(), form), spec.getTokenField());
    }

    static String verifierForm(String codeVerifier) {
        if (codeVerifier == null || codeVerifier.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return OauthEnvKeys.CODE_VERIFIER_FORM + OauthHttpSupport.encode(codeVerifier.trim());
    }

    static String requireToken(String body, String field) {
        String token = OauthJsonSupport.text(body, field);
        if (token == null || token.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return token;
    }

    static OauthExchangeSpecDTO spec(
            String tokenUrl, String clientId, String secretKey, String redirectKey, String field) {
        return OauthExchangeSpecDTO.builder()
                .tokenUrl(tokenUrl)
                .clientId(clientId)
                .secretKey(secretKey)
                .redirectKey(redirectKey)
                .tokenField(field)
                .clientForm(OauthEnvKeys.CLIENT_ID_FORM)
                .build();
    }

    static String clientForm(OauthExchangeSpecDTO spec) {
        if (spec.getClientForm() == null || spec.getClientForm().isBlank()) {
            return OauthEnvKeys.CLIENT_ID_FORM;
        }
        return spec.getClientForm();
    }
}
