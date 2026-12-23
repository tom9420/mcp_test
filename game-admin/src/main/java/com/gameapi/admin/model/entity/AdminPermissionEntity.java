package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 后台权限表行。 */
@Getter
@Setter
@TableName("admin_permission")
public class AdminPermissionEntity {

    /** 权限 ID。 */
    @TableId(value = "permission_id", type = IdType.INPUT)
    private Long permissionId;

    /** 权限码。 */
    private String permissionCode;

    /** 创建时间。 */
    private LocalDateTime createdAt;
}
