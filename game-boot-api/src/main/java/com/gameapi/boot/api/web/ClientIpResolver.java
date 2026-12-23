package com.gameapi.boot.api.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 解析客户端 IP。默认取直连地址，仅信任配置的代理才读转发头。 */
@Component
public class ClientIpResolver {

    private static final String FORWARDED_FOR = "X-Forwarded-For";

    private final Set<String> trustedProxies;

    /**
     * 构造 IP 解析器。
     *
     * @param trustedProxyText 逗号分隔的可信代理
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
        if (!trustedProxies.contains(remote.toLowerCase(Locale.ROOT))) {
            return remote;
        }
        String forwarded = request.getHeader(FORWARDED_FOR);
        if (forwarded == null || forwarded.isBlank()) {
            return remote;
        }
        return forwarded.split(",")[0].trim();
    }

    private static Set<String> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(raw.split(","))
                .map(item -> item.trim().toLowerCase(Locale.ROOT))
                .filter(item -> !item.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
