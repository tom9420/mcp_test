package com.gameapi.common;

import java.util.Locale;
import java.util.Set;

/**
 * C-end client headers. Names are fixed for batch 1.
 */
public final class ClientHeaders {

    public static final String PLATFORM = "X-Client-Platform";
    public static final String APP_VERSION = "X-App-Version";
    public static final String DEVICE_ID = "X-Device-Id";

    public static final String PLATFORM_H5 = "h5";
    public static final String PLATFORM_ANDROID = "android";
    public static final String PLATFORM_IOS = "ios";

    private static final Set<String> PLATFORMS = Set.of(
            PLATFORM_H5, PLATFORM_ANDROID, PLATFORM_IOS);

    private ClientHeaders() {
    }

    public static boolean isAllowedPlatform(String platform) {
        if (platform == null) {
            return false;
        }
        return PLATFORMS.contains(platform.trim().toLowerCase(Locale.ROOT));
    }

    public static String normalizePlatform(String platform) {
        return platform.trim().toLowerCase(Locale.ROOT);
    }
}
