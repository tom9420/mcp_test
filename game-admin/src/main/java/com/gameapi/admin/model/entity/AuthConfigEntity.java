package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 登录注册配置行。 */
@Getter
@Setter
@TableName("auth_config")
public class AuthConfigEntity {

    /** 配置键。 */
    @TableId(value = "config_key", type = IdType.INPUT)
    private String configKey;

    /** 当前值。 */
    private String configValue;

    /** 值类型。 */
    private String valueType;

    /** 是否固定只读。 */
    private Integer readonlyFlag;

    /** 配置版本。 */
    private Integer configVersion;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
