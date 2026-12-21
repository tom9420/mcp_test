package com.gameapi.common;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Normalizes raw request URIs before auth or header filters match a prefix.
 */
public final class RequestPaths {

    public static final String INTERNAL_PREFIX = "/internal";
    public static final String API_PREFIX = "/api";

    private static final char MATRIX_SEPARATOR = ';';
    private static final char PATH_SEPARATOR = '/';

    private RequestPaths() {
    }

    public static String normalize(String rawUri) {
        if (rawUri == null || rawUri.isEmpty()) {
            return "";
        }
        String decoded = decode(rawUri);
        String withoutMatrix = stripMatrix(decoded);
        return collapseSlashes(withoutMatrix);
    }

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
