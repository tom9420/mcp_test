package com.gameapi.user.service;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeLimitSnapshotDTO;

/** 按已发布配置读取冷却秒与频控上限。 */
public final class VerifyCodePolicy {

    private VerifyCodePolicy() {
        // 禁止实例化。
    }

    /**
     * 返回通道冷却秒数。
     *
     * @param channel 通道
     * @param snapshot 已发布快照
     * @return 冷却秒数
     */
    public static int cooldownSeconds(VerifyCodeChannel channel, VerifyCodeLimitSnapshotDTO snapshot) {
        return channel == VerifyCodeChannel.SMS ? snapshot.getSmsCooldownSeconds() : snapshot.getEmailCooldownSeconds();
    }

    /**
     * 返回通道有效期秒数。
     *
     * @param channel 通道
     * @param snapshot 已发布快照
     * @return 有效期秒数
     */
    public static int ttlSeconds(VerifyCodeChannel channel, VerifyCodeLimitSnapshotDTO snapshot) {
        return channel == VerifyCodeChannel.SMS ? snapshot.getSmsTtlSeconds() : snapshot.getEmailTtlSeconds();
    }

    /**
     * 返回账号每小时上限。
     *
     * @param channel 通道
     * @param snapshot 已发布快照
     * @return 上限
     */
    public static int accountHourly(VerifyCodeChannel channel, VerifyCodeLimitSnapshotDTO snapshot) {
        return channel == VerifyCodeChannel.SMS ? snapshot.getSmsAccountHourly() : snapshot.getEmailAccountHourly();
    }

    /**
     * 返回账号每日上限。日满后无论开关真假都持续到 UTC+0 次日 0 点。
     *
     * @param channel 通道
     * @param snapshot 已发布快照
     * @return 上限
     */
    public static int accountDaily(VerifyCodeChannel channel, VerifyCodeLimitSnapshotDTO snapshot) {
        return channel == VerifyCodeChannel.SMS ? snapshot.getSmsAccountDaily() : snapshot.getEmailAccountDaily();
    }

    /**
     * 返回 IP 每小时上限。
     *
     * @param channel 通道
     * @param snapshot 已发布快照
     * @return 上限
     */
    public static int ipHourly(VerifyCodeChannel channel, VerifyCodeLimitSnapshotDTO snapshot) {
        return channel == VerifyCodeChannel.SMS ? snapshot.getSmsIpHourly() : snapshot.getEmailIpHourly();
    }

    /**
     * 返回设备每小时上限。
     *
     * @param channel 通道
     * @param snapshot 已发布快照
     * @return 上限
     */
    public static int deviceHourly(VerifyCodeChannel channel, VerifyCodeLimitSnapshotDTO snapshot) {
        return channel == VerifyCodeChannel.SMS ? snapshot.getSmsDeviceHourly() : snapshot.getEmailDeviceHourly();
    }

    /**
     * 读取日满不自动加次数开关。本任务不据此提前恢复日计数。
     *
     * @param channel 通道
     * @param snapshot 已发布快照
     * @return 开关值
     */
    public static boolean dailyFullNoAutoIncrease(VerifyCodeChannel channel, VerifyCodeLimitSnapshotDTO snapshot) {
        return channel == VerifyCodeChannel.SMS
                ? snapshot.isSmsDailyFullNoAutoIncrease()
                : snapshot.isEmailDailyFullNoAutoIncrease();
    }
}
