package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 用户凭证表行。 */
@Getter
@Setter
@TableName("user_credential")
public class UserCredentialEntity {

    /** 用户 ID。 */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /** 密码哈希。 */
    private String passwordHash;

    /** 密码算法。 */
    private String passwordAlgo;

    /** 更新时间。 */
    private LocalDateTime updatedAt;

    /**
     * 返回凭证最近写入时间，供个人中心只读查询。
     *
     * @return 更新时间，可空
     */
    public LocalDateTime passwordChangedAt() {
        return updatedAt;
    }
}
