package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 用户设备行。 */
@Getter
@Setter
@TableName("user_device")
public class UserDeviceEntity {

    /** 设备行 ID。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 ID。 */
    private Long userId;

    /** 设备号。 */
    private String deviceId;

    /** 客户端平台。 */
    private String platform;

    /** 最近登录时间。 */
    private LocalDateTime lastLoginAt;

    /** 创建时间。 */
    private LocalDateTime createdAt;
}
