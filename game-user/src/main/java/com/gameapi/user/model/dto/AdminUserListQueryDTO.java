package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 后台用户列表查询条件。至少一项业务条件非空。 */
@Getter
@Builder
public class AdminUserListQueryDTO {

    /** 用户 ID，可空。 */
    private final Long userId;

    /** 小写邮箱，可空。 */
    private final String email;

    /** 规范化国家码，可空。 */
    private final String countryCode;

    /** 规范化手机号，可空。 */
    private final String phone;

    /** 账户状态码，可空。 */
    private final Integer status;

    /** 注册方式，可空。 */
    private final String registerMethod;

    /** 绑定方式，可空。 */
    private final String boundMethod;

    /** 页码，从 1 起。 */
    private final int page;

    /** 每页条数。 */
    private final int pageSize;

    /** 偏移量。 */
    private final int offset;
}
