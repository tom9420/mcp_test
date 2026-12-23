package com.gameapi.boot.api.web;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 解析客户端 IP。默认取直连地址，仅信任配置的代理才读转发头。 */
@Component
public class ClientIpResolver {

    private static final String FORWARDED_FOR = "X-Forwarded-For";

    private static final int IPV4_BITS = 32;

    private static final int IPV6_BITS = 128;

    private static final int BYTE_BITS = 8;

    private static final int IPV4_OCTETS = 4;

    private static final int OCTET_MAX_DIGITS = 3;

    private static final int OCTET_MAX = 255;

    private static final int BYTE_MASK = 0xFF;

    private final List<TrustedProxy> trustedProxies;

    /**
     * 构造 IP 解析器。
     *
     * @param trustedProxyText 逗号分隔的可信代理，支持精确 IP 或 CIDR
     */
    public ClientIpResolver(@Value("${game.auth.trusted-proxies:}") String trustedProxyText) {
        this.trustedProxies = parse(trustedProxyText);
    }

    /**
     * 解析当前请求的客户端 IP。
     *
     * @param request HTTP 请求
     * @return 客户端 IP
     */
    public String resolve(HttpServletRequest request) {
        String remote =
                request.getRemoteAddr() == null ? "" : request.getRemoteAddr().trim();
        if (!trusted(remote)) {
            return remote;
        }
        String forwarded = request.getHeader(FORWARDED_FOR);
        if (forwarded == null || forwarded.isBlank()) {
            return remote;
        }
        String client = firstClientHop(forwarded);
        return client == null ? remote : client;
    }

    private String firstClientHop(String forwarded) {
        String[] hops = forwarded.split(",", -1);
        for (int i = hops.length - 1; i >= 0; i--) {
            String hop = hops[i].trim();
            if (hop.isEmpty() || !validIp(hop)) {
                continue;
            }
            if (!trusted(hop)) {
                return hop;
            }
        }
        return null;
    }

    private boolean trusted(String ip) {
        if (!validIp(ip)) {
            return false;
        }
        for (TrustedProxy proxy : trustedProxies) {
            if (proxy.matches(ip)) {
                return true;
            }
        }
        return false;
    }

    private static List<TrustedProxy> parse(String raw) {
        List<TrustedProxy> parsed = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        for (String item : raw.split(",")) {
            TrustedProxy proxy = TrustedProxy.parse(item.trim());
            if (proxy != null) {
                parsed.add(proxy);
            }
        }
        return List.copyOf(parsed);
    }

    private static boolean validIp(String raw) {
        return literalAddress(raw) != null;
    }

    private static InetAddress literalAddress(String raw) {
        if (raw == null || raw.isBlank() || raw.indexOf('%') >= 0) {
            return null;
        }
        if (!looksLikeIp(raw)) {
            return null;
        }
        try {
            return InetAddress.getByName(raw);
        } catch (UnknownHostException ex) {
            return null;
        }
    }

    private static boolean looksLikeIp(String raw) {
        if (raw.indexOf(':') >= 0) {
            return raw.chars().allMatch(ch -> ch == ':' || ch == '.' || isHex(ch));
        }
        String[] parts = raw.split("\\.", -1);
        if (parts.length != IPV4_OCTETS) {
            return false;
        }
        for (String part : parts) {
            if (!ipv4Octet(part)) {
                return false;
            }
        }
        return true;
    }

    private static boolean ipv4Octet(String part) {
        if (part.isEmpty() || part.length() > OCTET_MAX_DIGITS) {
            return false;
        }
        for (int i = 0; i < part.length(); i++) {
            if (!Character.isDigit(part.charAt(i))) {
                return false;
            }
        }
        int value = Integer.parseInt(part);
        return value >= 0 && value <= OCTET_MAX;
    }

    private static boolean isHex(int ch) {
        return (ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f') || (ch >= 'A' && ch <= 'F');
    }

    private static final class TrustedProxy {

        private final byte[] network;
        private final int prefixBits;

        private TrustedProxy(byte[] network, int prefixBits) {
            this.network = network;
            this.prefixBits = prefixBits;
        }

        private static TrustedProxy parse(String raw) {
            if (raw == null || raw.isBlank()) {
                return null;
            }
            String value = raw.toLowerCase(Locale.ROOT);
            int slash = value.indexOf('/');
            String ip = slash < 0 ? value : value.substring(0, slash);
            InetAddress address = literalAddress(ip);
            if (address == null) {
                return null;
            }
            int maxBits = address.getAddress().length * BYTE_BITS;
            int prefix = slash < 0 ? maxBits : parsePrefix(value.substring(slash + 1), maxBits);
            if (prefix < 0) {
                return null;
            }
            return new TrustedProxy(address.getAddress(), prefix);
        }

        private static int parsePrefix(String raw, int maxBits) {
            if (raw.isEmpty()) {
                return -1;
            }
            for (int i = 0; i < raw.length(); i++) {
                if (!Character.isDigit(raw.charAt(i))) {
                    return -1;
                }
            }
            int prefix = Integer.parseInt(raw);
            if (prefix < 0 || prefix > maxBits) {
                return -1;
            }
            if (maxBits != IPV4_BITS && maxBits != IPV6_BITS) {
                return -1;
            }
            return prefix;
        }

        private boolean matches(String ip) {
            InetAddress address = literalAddress(ip);
            if (address == null) {
                return false;
            }
            byte[] candidate = address.getAddress();
            if (candidate.length != network.length) {
                return false;
            }
            int fullBytes = prefixBits / BYTE_BITS;
            for (int i = 0; i < fullBytes; i++) {
                if (candidate[i] != network[i]) {
                    return false;
                }
            }
            int remain = prefixBits % BYTE_BITS;
            if (remain == 0) {
                return true;
            }
            int mask = BYTE_MASK << (BYTE_BITS - remain);
            return (candidate[fullBytes] & mask) == (network[fullBytes] & mask);
        }
    }
}
