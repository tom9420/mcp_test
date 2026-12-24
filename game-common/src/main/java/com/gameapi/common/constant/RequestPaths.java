package com.gameapi.common.constant;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** 在鉴权或请求头过滤器匹配前缀前，规范化原始请求 URI。 */
public final class RequestPaths {

    /** 内部接口前缀。 */
    public static final String INTERNAL_PREFIX = "/internal";

    /** 需求清单中的内部接口前缀。 */
    public static final String API_INTERNAL_PREFIX = "/api/internal";

    /** C 端接口前缀。 */
    public static final String API_PREFIX = "/api";

    /** 后台接口前缀。 */
    public static final String ADMIN_PREFIX = "/admin";

    /** 需求清单中的后台接口前缀。 */
    public static final String API_ADMIN_PREFIX = "/api/admin";

    /** 后台登录路径。 */
    public static final String ADMIN_LOGIN_PATH = "/admin/auth/login";

    /** 后台钱包配置路径。 */
    public static final String ADMIN_WALLET_CONFIG_PATH = "/api/admin/wallet/config";

    /** 后台钱包调账路径。 */
    public static final String ADMIN_WALLET_ADJUST_PATH = "/api/admin/wallet/adjust";

    /** 后台钱包异常队列路径。 */
    public static final String ADMIN_WALLET_EXCEPTION_PATH = "/api/admin/wallet/exception";

    private static final char MATRIX_SEPARATOR = ';';

    private static final char PATH_SEPARATOR = '/';

    private RequestPaths() {
        // 禁止实例化。
    }

    /**
     * 解码、去掉矩阵参数并折叠重复斜杠。
     *
     * @param rawUri 原始 URI
     * @return 规范化路径
     */
    public static String normalize(String rawUri) {
        if (rawUri == null || rawUri.isEmpty()) {
            return "";
        }
        String decoded = decode(rawUri);
        String withoutMatrix = stripMatrix(decoded);
        return collapseSlashes(withoutMatrix);
    }

    /**
     * 判断规范化路径是否匹配前缀。
     *
     * @param normalizedPath 规范化路径
     * @param prefix 前缀
     * @return 匹配时返回 true
     */
    public static boolean matchesPrefix(String normalizedPath, String prefix) {
        if (normalizedPath == null || prefix == null || prefix.isEmpty()) {
            return false;
        }
        return normalizedPath.equals(prefix) || normalizedPath.startsWith(prefix + "/");
    }

    private static String decode(String rawUri) {
        try {
            return URLDecoder.decode(rawUri, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            return rawUri;
        }
    }

    private static String stripMatrix(String path) {
        StringBuilder out = new StringBuilder(path.length());
        int index = 0;
        while (index < path.length()) {
            char current = path.charAt(index);
            if (current == MATRIX_SEPARATOR) {
                while (index < path.length() && path.charAt(index) != PATH_SEPARATOR) {
                    index++;
                }
                continue;
            }
            out.append(current);
            index++;
        }
        return out.toString();
    }

    private static String collapseSlashes(String path) {
        if (path.isEmpty()) {
            return path;
        }
        StringBuilder out = new StringBuilder(path.length());
        boolean previousSlash = false;
        for (int i = 0; i < path.length(); i++) {
            char current = path.charAt(i);
            if (current == PATH_SEPARATOR) {
                if (!previousSlash) {
                    out.append(current);
                }
                previousSlash = true;
            } else {
                out.append(current);
                previousSlash = false;
            }
        }
        return out.toString();
    }
}
