package com.gameapi.common.constant;

import java.util.Locale;
import java.util.Set;

/** C 端客户端请求头。名称固定。 */
public final class ClientHeaders {

    /** 客户端平台头。 */
    public static final String PLATFORM = "X-Client-Platform";

    /** 应用版本头。 */
    public static final String APP_VERSION = "X-App-Version";

    /** 设备 ID 头。 */
    public static final String DEVICE_ID = "X-Device-Id";

    /** H5 平台。 */
    public static final String PLATFORM_H5 = "h5";

    /** Android 平台。 */
    public static final String PLATFORM_ANDROID = "android";

    /** iOS 平台。 */
    public static final String PLATFORM_IOS = "ios";

    /** 允许的平台集合。 */
    private static final Set<String> PLATFORMS = Set.of(PLATFORM_H5, PLATFORM_ANDROID, PLATFORM_IOS);

    private ClientHeaders() {
        // 禁止实例化。
    }

    /**
     * 判断平台是否受支持。
     *
     * @param platform 平台值
     * @return 受支持时返回 true
     */
    public static boolean isAllowedPlatform(String platform) {
        return platform != null && PLATFORMS.contains(platform.trim().toLowerCase(Locale.ROOT));
    }
}
