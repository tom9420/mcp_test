package com.gameapi.admin.enums;

/** 人工调账动作。 */
public enum WalletAdjustAction {
    /** 加款。 */
    CREDIT("加款"),
    /** 扣款。 */
    DEBIT("扣款"),
    /** 冻结。 */
    HOLD("冻结"),
    /** 解冻。 */
    RELEASE("解冻");

    private final String chineseName;

    WalletAdjustAction(String chineseName) {
        this.chineseName = chineseName;
    }

    /**
     * 解析动作名，接受英文码或原文中文。
     *
     * @param raw 原始动作
     * @return 动作，无法识别时返回 null
     */
    public static WalletAdjustAction fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        for (WalletAdjustAction action : values()) {
            if (action.name().equalsIgnoreCase(trimmed) || action.chineseName.equals(trimmed)) {
                return action;
            }
        }
        return null;
    }
}
