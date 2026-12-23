package com.gameapi.boot.api.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** 角色权限保存请求。 */
@Getter
@Setter
public class AdminRoleSaveRequest {

    /** 角色码。 */
    @NotBlank
    private String roleCode;

    /** 权限码列表。 */
    @NotEmpty
    private List<String> permissions;

    /** 变更原因。 */
    private String reason;
}
