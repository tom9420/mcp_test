package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 后台角色表行。 */
@Getter
@Setter
@TableName("admin_role")
public class AdminRoleEntity {

    /** 角色 ID。 */
    @TableId(value = "role_id", type = IdType.INPUT)
    private Long roleId;

    /** 角色码。 */
    private String roleCode;

    /** 角色名。 */
    private String roleName;

    /** 角色状态。 */
    private Integer status;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
