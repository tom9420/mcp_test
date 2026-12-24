package com.gameapi.user.oauth;

/** 读取第三方 JSON 中的字符串、布尔与数字字段。 */
public final class OauthJsonSupport {

    private OauthJsonSupport() {
        // 禁止实例化。
    }

    /**
     * 读取 JSON 字符串字段。找不到时返回 null。
     *
     * @param json JSON 文本
     * @param field 字段名
     * @return 字段值
     */
    public static String text(String json, String field) {
        return OauthHttpSupport.jsonString(json, field);
    }

    /**
     * 读取 JSON 布尔字段。找不到时返回 false。
     *
     * @param json JSON 文本
     * @param field 字段名
     * @return 字段为 true 时返回 true
     */
    public static boolean flag(String json, String field) {
        return "true".equals(rawValue(json, field)) || "true".equals(text(json, field));
    }

    /**
     * 读取 JSON 整数字段。找不到时返回 null。
     *
     * @param json JSON 文本
     * @param field 字段名
     * @return 整数值
     */
    public static Long number(String json, String field) {
        String raw = scalar(json, field);
        if (raw == null) {
            return null;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 读取字符串或数字形式的标识。
     *
     * @param json JSON 文本
     * @param field 字段名
     * @return 标识文本
     */
    public static String scalar(String json, String field) {
        String quoted = text(json, field);
        if (quoted != null) {
            return quoted;
        }
        return rawValue(json, field);
    }

    private static String rawValue(String json, String field) {
        int start = valueStart(json, field);
        if (start < 0) {
            return null;
        }
        int end = start;
        while (end < json.length() && isRawChar(json.charAt(end))) {
            end++;
        }
        if (end == start) {
            return null;
        }
        return json.substring(start, end);
    }

    private static int valueStart(String json, String field) {
        if (json == null || field == null) {
            return -1;
        }
        String key = "\"" + field + "\"";
        int keyAt = json.indexOf(key);
        if (keyAt < 0) {
            return -1;
        }
        int colon = json.indexOf(':', keyAt + key.length());
        if (colon < 0) {
            return -1;
        }
        int start = colon + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) {
            start++;
        }
        return start;
    }

    private static boolean isRawChar(char value) {
        return Character.isLetterOrDigit(value) || value == '-' || value == '+';
    }
}
