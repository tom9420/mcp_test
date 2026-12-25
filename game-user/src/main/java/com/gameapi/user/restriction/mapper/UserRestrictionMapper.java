package com.gameapi.user.restriction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserRestrictionEntity;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** user_restriction 单表访问。更新前按唯一键加行锁。 */
@Mapper
public interface UserRestrictionMapper extends BaseMapper<UserRestrictionEntity> {

    /**
     * 首次写入限制行。已存在同一用户同一类型时忽略。
     *
     * @param row 限制行
     * @return 影响行数
     */
    int insertIgnore(UserRestrictionEntity row);

    /**
     * 按用户与类型锁定当前限制行。
     *
     * @param userId 用户 ID
     * @param restrictionType 限制类型
     * @return 限制行，不存在时返回 null
     */
    UserRestrictionEntity lockByUserAndType(
            @Param("userId") long userId, @Param("restrictionType") String restrictionType);

    /**
     * 覆盖为有效限制。
     *
     * @param row 更新后的限制
     * @return 影响行数
     */
    int updateActive(UserRestrictionEntity row);

    /**
     * 将限制标为解除，并把备注置空。
     *
     * @param restrictionId 限制 ID
     * @param status 解除状态
     * @param reason 解除原因
     * @param operatorId 操作员 ID
     * @param updatedAt 更新时间
     * @return 影响行数
     */
    int lift(
            @Param("restrictionId") long restrictionId,
            @Param("status") int status,
            @Param("reason") String reason,
            @Param("operatorId") long operatorId,
            @Param("updatedAt") LocalDateTime updatedAt);

    /**
     * 读取用户当前仍有效的限制。
     *
     * @param userId 用户 ID
     * @param activeStatus 有效状态
     * @param now 当前 UTC 时间
     * @return 有效限制
     */
    List<UserRestrictionEntity> listActive(
            @Param("userId") long userId, @Param("activeStatus") int activeStatus, @Param("now") LocalDateTime now);
}
