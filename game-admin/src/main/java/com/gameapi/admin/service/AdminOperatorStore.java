package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.AdminOperatorRecord;
import java.time.LocalDateTime;
import java.util.Optional;

/** 后台操作员存储。 */
public interface AdminOperatorStore {

    /**
     * 按登录名查找操作员。
     *
     * @param loginName 登录名
     * @return 操作员
     */
    Optional<AdminOperatorRecord> findByLoginName(String loginName);

    /**
     * 按 ID 查找操作员。
     *
     * @param operatorId 操作员 ID
     * @return 操作员
     */
    Optional<AdminOperatorRecord> findById(long operatorId);

    /**
     * 是否已有超管操作员。
     *
     * @return 已有时返回 true
     */
    boolean hasSuperAdmin();

    /**
     * 创建操作员并绑定角色。
     *
     * @param loginName 登录名
     * @param passwordHash 密码哈希
     * @param roleCode 角色码
     * @return 操作员 ID
     */
    long createOperator(String loginName, String passwordHash, String roleCode);

    /**
     * 记录一次登录失败，必要时写入锁定截止时间。
     *
     * @param operatorId 操作员 ID
     * @param failedCount 失败次数
     * @param lockedUntil 锁定截止，可空
     */
    void recordLoginFailure(long operatorId, int failedCount, LocalDateTime lockedUntil);

    /**
     * 登录成功后清零失败计数。
     *
     * @param operatorId 操作员 ID
     */
    void clearLoginFailure(long operatorId);

    /**
     * 递增 Token 版本，使旧 JWT 失效。
     *
     * @param operatorId 操作员 ID
     */
    void bumpTokenVersion(long operatorId);

    /**
     * 停用操作员，供测试与后续任务使用。
     *
     * @param operatorId 操作员 ID
     */
    void disableOperator(long operatorId);
}
