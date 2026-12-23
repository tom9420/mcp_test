package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.AdminJwtClaims;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** 解析后台 JWT 分段与载荷。 */
final class AdminJwtParser {

    private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

    private AdminJwtParser() {
        // 禁止实例化。
    }

    static byte[] decodePart(String part) {
        try {
            return B64_DEC.decode(part);
        } catch (IllegalArgumentException ex) {
            ApiException invalid = unauthorized();
            invalid.initCause(ex);
            throw invalid;
        }
    }

    static AdminJwtClaims parsePayload(String payloadPart) {
        String json = decodeJson(payloadPart);
        long operatorId = readLong(json, "sub");
        int tokenVersion = (int) readLong(json, "tv");
        long exp = readLong(json, "exp");
        if (UtcTimes.now().getEpochSecond() >= exp) {
            throw new ApiException(
                    ApiCodes.TOKEN_EXPIRED, ApiMessages.TOKEN_EXPIRED.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
        }
        return AdminJwtClaims.builder()
                .operatorId(operatorId)
                .tokenVersion(tokenVersion)
                .build();
    }

    private static String decodeJson(String payloadPart) {
        try {
            return new String(B64_DEC.decode(payloadPart), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            ApiException invalid = unauthorized();
            invalid.initCause(ex);
            throw invalid;
        }
    }

    private static long readLong(String json, String field) {
        String key = "\"" + field + "\":";
        int start = json.indexOf(key);
        if (start < 0) {
            throw unauthorized();
        }
        int index = start + key.length();
        if (index < json.length() && json.charAt(index) == '"') {
            index++;
            int end = json.indexOf('"', index);
            return parseNumber(json.substring(index, end));
        }
        int end = index;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        return parseNumber(json.substring(index, end));
    }

    private static long parseNumber(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            ApiException invalid = unauthorized();
            invalid.initCause(ex);
            throw invalid;
        }
    }

    private static ApiException unauthorized() {
        return new ApiException(
                ApiCodes.UNAUTHORIZED, ApiMessages.INVALID_TOKEN.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
    }
}
