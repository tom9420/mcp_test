package com.gameapi.boot.api.model.vo;

import com.gameapi.user.model.dto.AdminUserListItemDTO;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 后台用户列表。 */
@Getter
@Builder
public class AdminUserListVO {

    /** 当前页。 */
    private final List<AdminUserListItemDTO> list;

    /** 总数。 */
    private final long total;
}
