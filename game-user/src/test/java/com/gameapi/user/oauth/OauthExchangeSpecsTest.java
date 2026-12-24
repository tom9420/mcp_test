package com.gameapi.user.oauth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.model.dto.OauthExchangeSpecDTO;
import org.junit.jupiter.api.Test;

/** 换票表单客户端标识字段。 */
class OauthExchangeSpecsTest {

    @Test
    void tiktokUsesClientKeyForm() {
        OauthExchangeSpecDTO spec = OauthExchangeSpecs.tiktokSpec("tiktok-key");
        assertEquals(OauthEnvKeys.CLIENT_KEY_FORM, spec.getClientForm());
        assertEquals(OauthEnvKeys.CLIENT_KEY_FORM, OauthTokenExchange.clientForm(spec));
        assertTrue(spec.getClientForm().contains("client_key="));
        assertFalse(spec.getClientForm().contains("client_id="));
    }

    @Test
    void googleKeepsClientIdForm() {
        OauthExchangeSpecDTO spec = OauthExchangeSpecs.google("google-id");
        assertEquals(OauthEnvKeys.CLIENT_ID_FORM, OauthTokenExchange.clientForm(spec));
    }
}
