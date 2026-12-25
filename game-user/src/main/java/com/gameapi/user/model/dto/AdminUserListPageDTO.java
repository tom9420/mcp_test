package com.gameapi.user.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 后台用户列表分页结果。 */
@Getter
@Builder
public class AdminUserListPageDTO {

    /** 当前页。 */
    private final List<AdminUserListItemDTO> list;

    /** 符合条件的总数。 */
    private final long total;
}
