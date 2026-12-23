package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gameapi.boot.api.web.ClientIpResolver;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/** 客户端 IP 解析边界。 */
class ClientIpResolverTest {

    private static final String REMOTE = "198.51.100.10";

    private static final String PROXY = "10.0.0.1";

    private static final String CLIENT = "203.0.113.5";

    private static final String SPOOFED = "6.6.6.6";

    @Test
    void untrustedRemoteIgnoresForwardedFor() {
        ClientIpResolver resolver = new ClientIpResolver(PROXY);
        MockHttpServletRequest request = request(REMOTE, SPOOFED);
        assertEquals(REMOTE, resolver.resolve(request));
    }

    @Test
    void trustedProxyTakesRightmostUntrustedHop() {
        ClientIpResolver resolver = new ClientIpResolver(PROXY);
        MockHttpServletRequest request = request(PROXY, SPOOFED + ", " + CLIENT);
        assertEquals(CLIENT, resolver.resolve(request));
    }

    @Test
    void leadingCommaDoesNotYieldBlankIp() {
        ClientIpResolver resolver = new ClientIpResolver(PROXY);
        MockHttpServletRequest request = request(PROXY, ", " + CLIENT);
        assertEquals(CLIENT, resolver.resolve(request));
    }

    @Test
    void allTrustedHopsFallBackToRemoteAddr() {
        ClientIpResolver resolver = new ClientIpResolver(PROXY + ",10.0.0.2");
        MockHttpServletRequest request = request(PROXY, "10.0.0.2");
        assertEquals(PROXY, resolver.resolve(request));
    }

    @Test
    void cidrTrustedProxyIsAccepted() {
        ClientIpResolver resolver = new ClientIpResolver("10.0.0.0/8");
        MockHttpServletRequest request = request("10.1.2.3", CLIENT);
        assertEquals(CLIENT, resolver.resolve(request));
    }

    private static MockHttpServletRequest request(String remote, String forwarded) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remote);
        request.addHeader("X-Forwarded-For", forwarded);
        return request;
    }
}
