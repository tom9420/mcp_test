package com.gameapi.user.admin.mapper;

import com.gameapi.user.model.dto.AdminUserAccountRowDTO;
import com.gameapi.user.model.dto.AdminUserListQueryDTO;
import com.gameapi.user.model.entity.UserOauthBindingEntity;
import com.gameapi.user.model.entity.UserRestrictionEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 后台用户列表与批量限制读取。动态条件全部使用 #{}。 */
@Mapper
public interface UserAdminQueryMapper {

    /**
     * 按条件分页读取账户行。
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
     * 批量读取仍有效的限制。
     *
     * @param userIds 用户 ID 列表
     * @param statusCode 有效状态
     * @param now 当前 UTC 时间
     * @return 限制行
     */
    List<UserRestrictionEntity> listActiveByUserIds(
            @Param("userIds") List<Long> userIds, @Param("statusCode") int statusCode, @Param("now") LocalDateTime now);

    /**
     * 批量读取第三方绑定。
     *
     * @param userIds 用户 ID
     * @return 绑定行
     */
    List<UserOauthBindingEntity> listOauthByUserIds(@Param("userIds") List<Long> userIds);
}
