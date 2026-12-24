package com.gameapi.user.oauth;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 用 Jackson 读取第三方 JSON 中的字符串、布尔与数字字段。 */
public final class OauthJsonSupport {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private OauthJsonSupport() {
        // 禁止实例化。
    }

    /**
     * 解析 JSON 文本。非法 JSON 返回 null。
     *
     * @param json JSON 文本
     * @return 根节点
     */
    public static JsonNode tree(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readTree(json);
        } catch (JacksonException ex) {
            return null;
        }
    }

    /**
     * 读取 JSON 字符串字段。找不到时返回 null。
     *
     * @param json JSON 文本
     * @param field 字段名
     * @return 字段值
     */
    public static String text(String json, String field) {
        JsonNode node = find(json, field);
        if (node == null || !node.isString()) {
            return null;
        }
        return node.asString();
    }

    /**
     * 读取 JSON 布尔字段。找不到时返回 false。
     *
     * @param json JSON 文本
     * @param field 字段名
     * @return 字段为 true 时返回 true
     */
    public static boolean flag(String json, String field) {
        JsonNode node = find(json, field);
        if (node == null) {
            return false;
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        return node.isString() && "true".equals(node.asString());
    }

    /**
     * 读取 JSON 整数字段。找不到时返回 null。
     *
     * @param json JSON 文本
     * @param field 字段名
     * @return 整数值
     */
    public static Long number(String json, String field) {
        JsonNode node = find(json, field);
        if (node == null) {
            return null;
        }
        if (node.isIntegralNumber()) {
            return node.longValue();
        }
        if (!node.isString()) {
            return null;
        }
        try {
            return Long.parseLong(node.asString());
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
        JsonNode node = find(json, field);
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isString() || node.isNumber() || node.isBoolean()) {
            return node.asString();
        }
        return null;
    }

    private static JsonNode find(String json, String field) {
        if (field == null || field.isBlank()) {
            return null;
        }
        return findField(tree(json), field);
    }

    private static JsonNode findField(JsonNode node, String field) {
        if (!searchable(node)) {
            return null;
        }
        JsonNode direct = directField(node, field);
        if (direct != null) {
            return direct;
        }
        for (JsonNode child : node) {
            JsonNode found = findField(child, field);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static JsonNode directField(JsonNode node, String field) {
        if (!node.isObject()) {
            return null;
        }
        JsonNode direct = node.get(field);
        if (usable(direct)) {
            return direct;
        }
        return null;
    }

    private static boolean searchable(JsonNode node) {
        return node != null && !node.isNull() && !node.isMissingNode();
    }

    private static boolean usable(JsonNode node) {
        return node != null && !node.isNull() && !node.isMissingNode();
    }
}
