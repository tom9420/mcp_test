package com.gameapi.user.service;

import com.gameapi.user.enums.UserRestrictionStatus;
import com.gameapi.user.enums.UserRestrictionType;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.model.dto.UserRestrictionCommandDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.model.dto.UserRestrictionSavedDTO;
import com.gameapi.user.model.entity.UserAccountEntity;
import com.gameapi.user.model.entity.UserRestrictionEntity;
import com.gameapi.user.restriction.mapper.UserRestrictionMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 与 XML 持久化账号限制。 */
public final class PlusUserRestrictionStore implements UserRestrictionStore {

    private final UserAccountMapper accountMapper;
    private final UserRestrictionMapper restrictionMapper;
    private final TransactionTemplate transactionTemplate;
    private final SnowflakeIdGenerator idGenerator;

    /**
     * 构造限制存储。
     *
     * @param accountMapper 账户 Mapper
     * @param restrictionMapper 限制 Mapper
     * @param transactionTemplate 用户库事务
     * @param idGenerator ID 生成器
     */
    public PlusUserRestrictionStore(
            UserAccountMapper accountMapper,
            UserRestrictionMapper restrictionMapper,
            TransactionTemplate transactionTemplate,
            SnowflakeIdGenerator idGenerator) {
        this.accountMapper = accountMapper;
        this.restrictionMapper = restrictionMapper;
        this.transactionTemplate = transactionTemplate;
        this.idGenerator = idGenerator;
    }

    @Override
    public UserRestrictionSavedDTO apply(UserRestrictionCommandDTO command) {
        UserRestrictionSavedDTO saved = transactionTemplate.execute(status -> applyLocked(command));
        if (saved == null) {
            throw new IllegalStateException("restriction apply returned empty");
        }
        return saved;
    }

    @Override
    public List<UserRestrictionRecordDTO> listActive(long userId) {
        List<UserRestrictionEntity> rows =
                restrictionMapper.listActive(userId, UserRestrictionStatus.ACTIVE.code(), UserRestrictionRows.utcNow());
        List<UserRestrictionRecordDTO> records = new ArrayList<>(rows.size());
        for (UserRestrictionEntity row : rows) {
            records.add(UserRestrictionRows.toRecord(row));
        }
        return List.copyOf(records);
    }

    @Override
    public boolean hasActive(long userId, UserRestrictionType restrictionType) {
        String typeName = restrictionType.name();
        for (UserRestrictionRecordDTO record : listActive(userId)) {
            if (record.typeIs(typeName)) {
                return true;
            }
        }
        return false;
    }

    private UserRestrictionSavedDTO applyLocked(UserRestrictionCommandDTO command) {
        UserAccountEntity account = accountMapper.lockByUserId(command.getUserId());
        if (account == null) {
            throw UserRestrictionRows.userMissing();
        }
        LocalDateTime now = UserRestrictionRows.utcNow();
        restrictionMapper.insertIgnore(UserRestrictionRows.seedRow(command, now, idGenerator));
        UserRestrictionEntity current = restrictionMapper.lockByUserAndType(command.getUserId(), command.typeName());
        if (current == null) {
            throw new IllegalStateException("restriction row missing after insert");
        }
        if (command.lifted()) {
            return lift(current, command, now);
        }
        return activate(current, command, now);
    }

    private UserRestrictionSavedDTO activate(
            UserRestrictionEntity current, UserRestrictionCommandDTO command, LocalDateTime now) {
        String before = UserRestrictionRows.summary(current);
        if (UserRestrictionRows.sameActive(current, command, now)) {
            return unchanged(before);
        }
        current.setStatus(UserRestrictionStatus.ACTIVE.code());
        current.setReason(command.getReason());
        current.setRemark(command.getRemark());
        current.setExpireAt(now.plusSeconds(command.getDurationSeconds()));
        current.setOperatorId(command.getOperatorId());
        current.setUpdatedAt(now);
        restrictionMapper.updateActive(current);
        return changed(before, UserRestrictionRows.summary(current));
    }

    private UserRestrictionSavedDTO lift(
            UserRestrictionEntity current, UserRestrictionCommandDTO command, LocalDateTime now) {
        String before = UserRestrictionRows.summary(current);
        if (!current.effectiveAt(now)) {
            return unchanged(before);
        }
        restrictionMapper.lift(
                current.getRestrictionId(),
                UserRestrictionStatus.LIFTED.code(),
                command.getReason(),
                command.getOperatorId(),
                now);
        current.setStatus(UserRestrictionStatus.LIFTED.code());
        current.setReason(command.getReason());
        current.setRemark(null);
        current.setUpdatedAt(now);
        return changed(before, UserRestrictionRows.summary(current));
    }

    private static UserRestrictionSavedDTO unchanged(String before) {
        return UserRestrictionSavedDTO.builder()
                .success(true)
                .changed(false)
                .beforeValue(before)
                .afterValue(before)
                .build();
    }

    private static UserRestrictionSavedDTO changed(String before, String after) {
        return UserRestrictionSavedDTO.builder()
                .success(true)
                .changed(true)
                .beforeValue(before)
                .afterValue(after)
                .build();
    }
}
