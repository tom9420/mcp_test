package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 第三方登录绑定行。 */
@Getter
@Setter
@TableName("user_oauth_binding")
public class UserOauthBindingEntity {

    /** 绑定行 ID。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 ID。 */
    private Long userId;

    /** 提供方。 */
    private String provider;

    /** 平台用户 ID。 */
    private String providerUserId;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
