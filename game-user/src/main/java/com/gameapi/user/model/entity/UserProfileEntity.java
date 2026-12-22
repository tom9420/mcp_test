package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 用户资料表行。 */
@Getter
@Setter
@TableName("user_profile")
public class UserProfileEntity {

    /** 用户 ID。 */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /** 昵称。 */
    private String nickname;

    /** 头像地址。 */
    private String avatarUrl;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
