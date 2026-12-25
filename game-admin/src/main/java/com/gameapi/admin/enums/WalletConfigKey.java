package com.gameapi.admin.enums;

import com.gameapi.admin.constant.WalletAdminLimits;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.WalletApiMessages;
import com.gameapi.common.exception.ApiException;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.List;

/** 钱包配置键目录。 */
public enum WalletConfigKey {
    /** 发布版本，只读元数据。 */
    CONFIG_VERSION("wallet.meta.configVersion", WalletConfigValueType.INT, true, "1"),
    /** 最低 Redeem。 */
    MIN_REDEEM_SC("minRedeemSc", WalletConfigValueType.DECIMAL, false, "50.00"),
    /** 处理中 Redeem 上限。 */
    PENDING_REDEEM_MAX("pendingRedeemMax", WalletConfigValueType.INT, false, "1"),
    /** GC 必须为整数。 */
    GC_INTEGER_ONLY("gcIntegerOnly", WalletConfigValueType.BOOL, true, "true"),
    /** SC 小数位数。 */
    SC_SCALE("scScale", WalletConfigValueType.INT, true, "2"),
    /** GC 与 SC 不可兑换。 */
    GC_SC_CONVERTIBLE("gcScConvertible", WalletConfigValueType.BOOL, true, "false"),
    /** 禁止负余额。 */
    NEGATIVE_BALANCE_FORBIDDEN("negativeBalanceForbidden", WalletConfigValueType.BOOL, true, "true"),
    /** Redeem 需要 KYC。 */
    KYC_REQUIRED_FOR_REDEEM("kycRequiredForRedeem", WalletConfigValueType.BOOL, true, "true");

    private final String keyName;
    private final WalletConfigValueType type;
    private final boolean readonlyFlag;
    private final String seedValue;

    WalletConfigKey(String configKey, WalletConfigValueType valueType, boolean readonly, String defaultValue) {
        this.keyName = configKey;
        this.type = valueType;
        this.readonlyFlag = readonly;
        this.seedValue = defaultValue;
    }

    /**
     * 返回落库键名。
     *
     * @return 配置键
     */
    public String key() {
        return keyName;
    }

    /**
     * 返回值类型。
     *
     * @return 类型
     */
    public WalletConfigValueType valueType() {
        return type;
    }

    /**
     * 是否固定只读。
     *
     * @return 只读时返回 true
     */
    public boolean readonly() {
        return readonlyFlag;
    }

    /**
     * 返回种子默认值。
     *
     * @return 默认值
     */
    public String defaultValue() {
        return seedValue;
    }

    /**
     * 按键名查找目录项。
     *
     * @param configKey 配置键
     * @return 目录项，未知时返回 null
     */
    public static WalletConfigKey fromKey(String configKey) {
        if (configKey == null) {
            return null;
        }
        for (WalletConfigKey item : values()) {
            if (item.keyName.equals(configKey)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 返回全部目录键。
     *
     * @return 键列表
     */
    public static List<String> catalogKeys() {
        List<String> keys = new ArrayList<>();
        for (WalletConfigKey item : values()) {
            keys.add(item.keyName);
        }
        return List.copyOf(keys);
    }

    /**
     * 规范化可写配置值。
     *
     * @param rawValue 原始值
     * @return 规范化后的值
     */
    public String normalized(String rawValue) {
        if (rawValue == null || rawValue.isBlank() || rawValue.length() > WalletAdminLimits.CONFIG_VALUE_MAX) {
            throw invalidValue();
        }
        String trimmed = rawValue.trim();
        if (this == MIN_REDEEM_SC) {
            return normalizeMinRedeem(trimmed);
        }
        if (this == PENDING_REDEEM_MAX) {
            return normalizePendingMax(trimmed);
        }
        throw invalidValue();
    }

    private static String normalizeMinRedeem(String trimmed) {
        BigDecimal amount;
        try {
            amount = new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            ApiException invalid = invalidValue();
            invalid.initCause(ex);
            throw invalid;
        }
        if (amount.scale() > WalletAdminLimits.SC_SCALE || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw invalidValue();
        }
        return amount.setScale(WalletAdminLimits.SC_SCALE).toPlainString();
    }

    private static String normalizePendingMax(String trimmed) {
        int parsed;
        try {
            parsed = Integer.parseInt(trimmed);
        } catch (NumberFormatException ex) {
            ApiException invalid = invalidValue();
            invalid.initCause(ex);
            throw invalid;
        }
        if (parsed < WalletAdminLimits.PENDING_REDEEM_MIN || parsed > WalletAdminLimits.PENDING_REDEEM_MAX) {
            throw invalidValue();
        }
        return Integer.toString(parsed);
    }

    private static ApiException invalidValue() {
        return new ApiException(
                ApiCodes.BAD_REQUEST,
                WalletApiMessages.CONFIG_VALUE_INVALID.text(),
                HttpURLConnection.HTTP_BAD_REQUEST);
    }
}
