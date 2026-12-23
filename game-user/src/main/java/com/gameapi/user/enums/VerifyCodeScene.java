package com.gameapi.user.enums;

/** 验证码业务场景。通道由场景决定。 */
public enum VerifyCodeScene {
    /** 手机号注册。 */
    PHONE_REGISTER(VerifyCodeChannel.SMS, false, true, false),
    /** 手机验证码登录。 */
    PHONE_LOGIN(VerifyCodeChannel.SMS, false, false, true),
    /** 绑定手机号，必须已登录。 */
    PHONE_BIND(VerifyCodeChannel.SMS, true, false, false),
    /** 邮箱注册。 */
    EMAIL_REGISTER(VerifyCodeChannel.EMAIL, false, true, false),
    /** 邮箱验证码登录。 */
    EMAIL_LOGIN(VerifyCodeChannel.EMAIL, false, false, true),
    /** 设置邮箱密码，必须已登录。 */
    EMAIL_PASSWORD_SET(VerifyCodeChannel.EMAIL, true, false, false),
    /** 找回邮箱密码。 */
    EMAIL_PASSWORD_RESET(VerifyCodeChannel.EMAIL, false, false, false);

    private final VerifyCodeChannel deliveryChannel;
    private final boolean needsLogin;
    private final boolean usesRegisterSwitch;
    private final boolean usesLoginSwitch;

    VerifyCodeScene(
            VerifyCodeChannel deliveryChannel,
            boolean needsLogin,
            boolean usesRegisterSwitch,
            boolean usesLoginSwitch) {
        this.deliveryChannel = deliveryChannel;
        this.needsLogin = needsLogin;
        this.usesRegisterSwitch = usesRegisterSwitch;
        this.usesLoginSwitch = usesLoginSwitch;
    }

    /**
     * 返回投递通道。
     *
     * @return 通道
     */
    public VerifyCodeChannel channel() {
        return deliveryChannel;
    }

    /**
     * 该场景发码是否必须登录。
     *
     * @return 必须登录时返回 true
     */
    public boolean loginRequired() {
        return needsLogin;
    }

    /**
     * 是否受注册开关约束。
     *
     * @return 受注册开关约束时返回 true
     */
    public boolean registerSwitch() {
        return usesRegisterSwitch;
    }

    /**
     * 是否受登录开关约束。
     *
     * @return 受登录开关约束时返回 true
     */
    public boolean loginSwitch() {
        return usesLoginSwitch;
    }

    /**
     * 是否走短信通道。
     *
     * @return 短信场景返回 true
     */
    public boolean sms() {
        return deliveryChannel == VerifyCodeChannel.SMS;
    }

    /**
     * 是否走邮箱通道。
     *
     * @return 邮箱场景返回 true
     */
    public boolean email() {
        return deliveryChannel == VerifyCodeChannel.EMAIL;
    }

    /**
     * 按请求值解析场景。
     *
     * @param raw 原始场景
     * @return 场景，非法时返回 null
     */
    public static VerifyCodeScene fromRaw(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        for (VerifyCodeScene scene : values()) {
            if (scene.name().equals(trimmed)) {
                return scene;
            }
        }
        return null;
    }
}
