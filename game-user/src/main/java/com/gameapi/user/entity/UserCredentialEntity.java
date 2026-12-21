package com.gameapi.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * user_credential row.
 */
@Getter
@Setter
@TableName("user_credential")
public class UserCredentialEntity {

    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;
    private String passwordHash;
    private String passwordAlgo;
    private LocalDateTime updatedAt;
}
