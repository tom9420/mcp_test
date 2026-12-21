package com.gameapi.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * user_account row.
 */
@Getter
@Setter
@TableName("user_account")
public class UserAccountEntity {

    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;
    private String loginName;
    private Integer status;
    private String registerIp;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
