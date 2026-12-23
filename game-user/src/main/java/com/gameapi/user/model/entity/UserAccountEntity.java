package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 用户账户表行。 */
@Getter
@Setter
@TableName("user_account")
public class UserAccountEntity {

    /** 用户 ID。 */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /** 登录名。 */
    private String loginName;

    /** 规范化国家码。 */
    private String countryCode;

    /** 规范化手机号。 */
    private String phone;

    /** 小写邮箱。 */
    private String email;

    /** 注册方式。 */
    private String registerMethod;

    /** 注册时协议版本。 */
    private String agreementVersion;

    /** 账户状态。 */
    private Integer status;

    /** 注册 IP。 */
    private String registerIp;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
