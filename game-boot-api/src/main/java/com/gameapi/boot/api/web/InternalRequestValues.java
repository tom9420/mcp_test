package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiMessages;
import com.gameapi.common.HttpStatuses;

/**
 * Parses internal request identifiers without accepting malformed numbers.
 */
final class InternalRequestValues {

    static final long MIN_USER_ID = 1L;
    static final long MIN_TTL_SECONDS = 1L;
    static final long MAX_TTL_SECONDS = 86400L;

    private InternalRequestValues() {
    }

    static long requireUserId(Object raw) {
        long userId = requireWholeNumber(raw, ApiMessages.INVALID_USER_ID);
        if (userId < MIN_USER_ID) {
            throw badRequest(ApiMessages.INVALID_USER_ID);
        }
        return userId;
    }

    static Long optionalTtlSeconds(Object raw) {
        if (raw == null) {
            return null;
        }
        long ttlSeconds = requireWholeNumber(raw, ApiMessages.INVALID_TTL_SECONDS);
        if (ttlSeconds < MIN_TTL_SECONDS || ttlSeconds > MAX_TTL_SECONDS) {
            throw badRequest(ApiMessages.INVALID_TTL_SECONDS);
        }
        return ttlSeconds;
    }

    private static long requireWholeNumber(Object raw, String message) {
        if (raw == null) {
            throw badRequest(message);
        }
        if (raw instanceof Number number) {
            double asDouble = number.doubleValue();
            long asLong = number.longValue();
            if (Double.compare(asDouble, (double) asLong) != 0) {
                throw badRequest(message);
            }
            return asLong;
        }
        String text = String.valueOf(raw).trim();
        if (text.isEmpty()) {
            throw badRequest(message);
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            ApiException invalid = badRequest(message);
            invalid.initCause(ex);
            throw invalid;
        }
    }

    private static ApiException badRequest(String message) {
        return new ApiException(ApiCodes.BAD_REQUEST, message, HttpStatuses.BAD_REQUEST);
    }
}
