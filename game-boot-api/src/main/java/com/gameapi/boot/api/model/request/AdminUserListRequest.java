package com.gameapi.boot.api.model.request;

import lombok.Getter;
import lombok.Setter;

/** 后台用户列表查询参数。 */
@Getter
@Setter
public class AdminUserListRequest {

    /** 用户 ID，与 uid 同义。 */
    private Long userId;

    /** 原文 uid。 */
    private Long uid;

    /** 完整邮箱，仅作查询条件。 */
    private String email;

    /** 完整手机号，仅作查询条件。 */
    private String phone;

    /** 国家码。 */
    private String countryCode;

    /** 渠道。当前无渠道列。 */
    private String channel;

    /** 账户状态。 */
    private String status;

    /** 注册方式。 */
    private String registerMethod;

    /** 绑定方式。 */
    private String boundMethod;

    /** 页码。 */
    private Integer page;

    /** 每页条数。 */
    private Integer pageSize;
}
