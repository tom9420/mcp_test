package com.gameapi.user.service;

import com.gameapi.user.model.dto.AdminUserAccountRowDTO;
import com.gameapi.user.model.dto.AdminUserListQueryDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 后台用户列表与资料只读查询。 */
public interface UserAdminQueryStore {

    /**
     * 按条件分页读取账户。
     *
     * @param query 查询条件
     * @return 账户行
     */
    List<AdminUserAccountRowDTO> listAccounts(AdminUserListQueryDTO query);

    /**
     * 按相同条件统计账户数。
     *
     * @param query 查询条件
     * @return 总数
     */
    long countAccounts(AdminUserListQueryDTO query);

    /**
     * 判断用户是否存在。
     *
     * @param userId 用户 ID
     * @return 存在时返回 true
     */
    boolean exists(long userId);

    /**
     * 读取注册时间。
     *
     * @param userId 用户 ID
     * @return 注册时间
     */
    Optional<java.time.LocalDateTime> createdAt(long userId);

    /**
     * 批量读取昵称。
     *
     * @param userIds 用户 ID
     * @return 用户到昵称
     */
    Map<Long, String> nicknames(List<Long> userIds);

    /**
     * 批量读取仍有效的限制。
     *
     * @param userIds 用户 ID
     * @return 限制记录
     */
    List<UserRestrictionRecordDTO> listActiveByUserIds(List<Long> userIds);

    /**
     * 批量读取第三方提供方。
     *
     * @param userIds 用户 ID
     * @return 用户到提供方名
     */
    Map<Long, List<String>> oauthProviders(List<Long> userIds);
}
