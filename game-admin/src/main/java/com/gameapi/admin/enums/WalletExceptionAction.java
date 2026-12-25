package com.gameapi.admin.enums;

/** 异常账务处理动作。只记录，不改余额。 */
public enum WalletExceptionAction {
    /** 已核对。 */
    REVIEWED("已核对"),
    /** 忽略。 */
    IGNORED("忽略");

    private final String chineseName;

    WalletExceptionAction(String chineseName) {
        this.chineseName = chineseName;
    }

    /**
     * 解析处理动作。
     *
     * @param raw 原始动作
     * @return 动作，无法识别时返回 null
     */
    public static WalletExceptionAction fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        for (WalletExceptionAction action : values()) {
            if (action.name().equalsIgnoreCase(trimmed) || action.chineseName.equals(trimmed)) {
                return action;
            }
        }
        return null;
    }
}
