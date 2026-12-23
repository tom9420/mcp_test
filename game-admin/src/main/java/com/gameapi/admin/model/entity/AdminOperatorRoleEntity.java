package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** 后台操作员角色关系行。 */
@Getter
@Setter
@TableName("admin_operator_role")
public class AdminOperatorRoleEntity {

    /** 操作员 ID。 */
    private Long operatorId;

    /** 角色 ID。 */
    private Long roleId;
}
