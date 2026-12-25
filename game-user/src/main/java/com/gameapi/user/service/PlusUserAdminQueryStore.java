package com.gameapi.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gameapi.user.admin.mapper.UserAdminQueryMapper;
import com.gameapi.user.constant.AdminUserLimits;
import com.gameapi.user.enums.UserRestrictionStatus;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import com.gameapi.user.model.dto.AdminUserAccountRowDTO;
import com.gameapi.user.model.dto.AdminUserListQueryDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.model.entity.UserAccountEntity;
import com.gameapi.user.model.entity.UserOauthBindingEntity;
import com.gameapi.user.model.entity.UserProfileEntity;
import com.gameapi.user.model.entity.UserRestrictionEntity;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 通过 XML 与 MyBatis-Plus 读取后台用户列表。凭证查询不在本存储。 */
public final class PlusUserAdminQueryStore implements UserAdminQueryStore {

    private final UserAdminQueryMapper queryMapper;
    private final UserAccountMapper accountMapper;
    private final UserProfileMapper profileMapper;

    /**
     * 构造后台用户查询存储。
     *
     * @param queryMapper 列表 Mapper
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     */
    public PlusUserAdminQueryStore(
            UserAdminQueryMapper queryMapper, UserAccountMapper accountMapper, UserProfileMapper profileMapper) {
        this.queryMapper = queryMapper;
        this.accountMapper = accountMapper;
        this.profileMapper = profileMapper;
    }

    @Override
    public List<AdminUserAccountRowDTO> listAccounts(AdminUserListQueryDTO query) {
        return queryMapper.listAccounts(query);
    }

    @Override
    public long countAccounts(AdminUserListQueryDTO query) {
        return queryMapper.countAccounts(query);
    }

    @Override
    public boolean exists(long userId) {
        LambdaQueryWrapper<UserAccountEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(UserAccountEntity::getUserId).eq(UserAccountEntity::getUserId, userId);
        return accountMapper.selectOne(wrapper) != null;
    }

    @Override
    public Optional<LocalDateTime> createdAt(long userId) {
        LambdaQueryWrapper<UserAccountEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(UserAccountEntity::getUserId, UserAccountEntity::getCreatedAt)
                .eq(UserAccountEntity::getUserId, userId);
        UserAccountEntity account = accountMapper.selectOne(wrapper);
        if (account == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(account.getCreatedAt());
    }

    @Override
    public Map<Long, String> nicknames(List<Long> userIds) {
        Map<Long, String> names = new HashMap<>();
        if (userIds.isEmpty()) {
            return names;
        }
        requireBatch(userIds);
        LambdaQueryWrapper<UserProfileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(UserProfileEntity::getUserId, UserProfileEntity::getNickname)
                .in(UserProfileEntity::getUserId, userIds);
        for (UserProfileEntity profile : profileMapper.selectList(wrapper)) {
            names.put(profile.getUserId(), UserRestrictionRows.blankToNull(profile.getNickname()));
        }
        return names;
    }

    @Override
    public List<UserRestrictionRecordDTO> listActiveByUserIds(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        requireBatch(userIds);
        List<UserRestrictionEntity> rows = queryMapper.listActiveByUserIds(
                userIds, UserRestrictionStatus.ACTIVE.code(), UserRestrictionRows.utcNow());
        List<UserRestrictionRecordDTO> records = new ArrayList<>(rows.size());
        for (UserRestrictionEntity row : rows) {
            records.add(UserRestrictionRows.toRecord(row));
        }
        return List.copyOf(records);
    }

    @Override
    public Map<Long, List<String>> oauthProviders(List<Long> userIds) {
        Map<Long, List<String>> grouped = new HashMap<>();
        if (userIds.isEmpty()) {
            return grouped;
        }
        requireBatch(userIds);
        for (UserOauthBindingEntity row : queryMapper.listOauthByUserIds(userIds)) {
            AdminUserGroups.appendProvider(grouped, row);
        }
        return grouped;
    }

    private static void requireBatch(List<Long> userIds) {
        if (userIds.size() > AdminUserLimits.LIST_BATCH_LIMIT) {
            throw new IllegalStateException("admin user batch exceeds limit");
        }
    }
}
