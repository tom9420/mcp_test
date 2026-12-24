package com.gameapi.user.model.dto;

import com.gameapi.common.util.UtcTimes;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.Builder;
import lombok.Getter;

/** 后台列表读取的账户行。不含密码与完整联系方式以外的敏感列由上层脱敏。 */
@Getter
@Builder
public class AdminUserAccountRowDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 注册方式。 */
    private final String registerMethod;

    /** 规范化手机号，可空。 */
    private final String phone;

    /** 小写邮箱，可空。 */
    private final String email;

    /** 账户状态码。 */
    private final int status;

    /** 注册时间。 */
    private final LocalDateTime createdAt;

    /**
     * 返回 UTC+0 注册时间。
     *
     * @return UTC ISO-8601 时间，注册时间为空时返回 null
     */
    public String createdAtUtc() {
        if (createdAt == null) {
            return null;
        }
        return UtcTimes.format(createdAt.toInstant(ZoneOffset.UTC));
    }
}
