package com.gameapi.user.model.dto;

import com.gameapi.common.util.UtcTimes;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.Builder;
import lombok.Getter;

/** 个人中心只读查询得到的用户资料。不含密码材料。 */
@Getter
@Builder
public class UserProfileRecordDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 注册方式。 */
    private final String registerMethod;

    /** 账户状态码。 */
    private final int status;

    /** 规范化手机号，可空。 */
    private final String phone;

    /** 小写邮箱，可空。 */
    private final String email;

    /** 昵称，可空。 */
    private final String nickname;

    /** 头像地址，可空。 */
    private final String avatarUrl;

    /** 是否已设置密码。 */
    private final boolean passwordSet;

    /** 最近一次写入密码的 UTC 时间，未设密码时为空。 */
    private final LocalDateTime passwordUpdatedAt;

    /**
     * 已设密码时返回 UTC+0 改密时间，否则为空。
     *
     * @return UTC ISO-8601 时间，未设密码时为 null
     */
    public String lastPasswordUpdateUtc() {
        if (!passwordSet || passwordUpdatedAt == null) {
            return null;
        }
        return UtcTimes.format(passwordUpdatedAt.toInstant(ZoneOffset.UTC));
    }
}
