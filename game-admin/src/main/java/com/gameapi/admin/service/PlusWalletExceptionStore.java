package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.gameapi.admin.enums.WalletExceptionStatus;
import com.gameapi.admin.mapper.WalletExceptionActionMapper;
import com.gameapi.admin.mapper.WalletExceptionMapper;
import com.gameapi.admin.model.dto.WalletExceptionActionRecord;
import com.gameapi.admin.model.dto.WalletExceptionQuery;
import com.gameapi.admin.model.dto.WalletExceptionRecord;
import com.gameapi.admin.model.entity.WalletExceptionActionEntity;
import com.gameapi.admin.model.entity.WalletExceptionEntity;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.service.SnowflakeIdGenerator;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.transaction.support.TransactionTemplate;

/** 通过 MyBatis-Plus 持久化异常队列与处理记录。 */
public final class PlusWalletExceptionStore implements WalletExceptionStore {

    private static final String PROCESS_DONE = "PROCESSED";

    private final WalletExceptionMapper exceptionMapper;
    private final WalletExceptionActionMapper actionMapper;
    private final TransactionTemplate transactionTemplate;
    private final SnowflakeIdGenerator idGenerator;

    /**
     * 构造异常存储。
     *
     * @param exceptionMapper 异常 Mapper
     * @param actionMapper 处理记录 Mapper
     * @param transactionTemplate 事务模板
     * @param idGenerator ID 生成器
     */
    public PlusWalletExceptionStore(
            WalletExceptionMapper exceptionMapper,
            WalletExceptionActionMapper actionMapper,
            TransactionTemplate transactionTemplate,
            SnowflakeIdGenerator idGenerator) {
        this.exceptionMapper = exceptionMapper;
        this.actionMapper = actionMapper;
        this.transactionTemplate = transactionTemplate;
        this.idGenerator = idGenerator;
    }

    @Override
    public List<WalletExceptionRecord> list(WalletExceptionQuery query) {
        LambdaQueryWrapper<WalletExceptionEntity> wrapper = new LambdaQueryWrapper<WalletExceptionEntity>()
                .select(
                        WalletExceptionEntity::getExceptionId,
                        WalletExceptionEntity::getUserId,
                        WalletExceptionEntity::getCurrency,
                        WalletExceptionEntity::getExceptionType,
                        WalletExceptionEntity::getStatus,
                        WalletExceptionEntity::getDetail)
                .orderByAsc(WalletExceptionEntity::getExceptionId)
                .last("LIMIT " + query.getPageSize());
        if (query.getLastId() != null) {
            wrapper.gt(WalletExceptionEntity::getExceptionId, query.getLastId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(WalletExceptionEntity::getStatus, query.getStatus());
        }
        if (query.getUserId() != null) {
            wrapper.eq(WalletExceptionEntity::getUserId, query.getUserId());
        }
        List<WalletExceptionRecord> records = new ArrayList<>();
        for (WalletExceptionEntity row : exceptionMapper.selectList(wrapper)) {
            records.add(toRecord(row));
        }
        return List.copyOf(records);
    }

    @Override
    public Optional<WalletExceptionRecord> findById(long exceptionId) {
        WalletExceptionEntity row = exceptionMapper.selectOne(new LambdaQueryWrapper<WalletExceptionEntity>()
                .eq(WalletExceptionEntity::getExceptionId, exceptionId)
                .select(
                        WalletExceptionEntity::getExceptionId,
                        WalletExceptionEntity::getUserId,
                        WalletExceptionEntity::getCurrency,
                        WalletExceptionEntity::getExceptionType,
                        WalletExceptionEntity::getStatus,
                        WalletExceptionEntity::getDetail));
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(toRecord(row));
    }

    @Override
    public Optional<WalletExceptionActionRecord> findAction(long exceptionId, String action) {
        WalletExceptionActionEntity row = actionMapper.selectOne(new LambdaQueryWrapper<WalletExceptionActionEntity>()
                .eq(WalletExceptionActionEntity::getExceptionId, exceptionId)
                .eq(WalletExceptionActionEntity::getAction, action)
                .select(
                        WalletExceptionActionEntity::getActionId,
                        WalletExceptionActionEntity::getExceptionId,
                        WalletExceptionActionEntity::getAction,
                        WalletExceptionActionEntity::getReason,
                        WalletExceptionActionEntity::getProcessStatus));
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(toAction(row));
    }

    @Override
    public <T> T inProcessLock(long exceptionId, Supplier<T> action) {
        T result = transactionTemplate.execute(status -> {
            WalletExceptionEntity locked = exceptionMapper.lockById(exceptionId);
            if (locked == null) {
                return action.get();
            }
            return action.get();
        });
        if (result == null) {
            throw new IllegalStateException("wallet exception process returned empty result");
        }
        return result;
    }

    @Override
    public WalletExceptionActionRecord appendAction(long exceptionId, String action, String reason, long operatorId) {
        LocalDateTime now = utcNow();
        WalletExceptionActionEntity entity = new WalletExceptionActionEntity();
        entity.setActionId(idGenerator.nextId());
        entity.setExceptionId(exceptionId);
        entity.setAction(action);
        entity.setReason(reason);
        entity.setOperatorId(operatorId);
        entity.setProcessStatus(PROCESS_DONE);
        entity.setCreatedAt(now);
        actionMapper.insert(entity);
        exceptionMapper.update(
                null,
                new LambdaUpdateWrapper<WalletExceptionEntity>()
                        .eq(WalletExceptionEntity::getExceptionId, exceptionId)
                        .set(WalletExceptionEntity::getStatus, WalletExceptionStatus.PROCESSED.code())
                        .set(WalletExceptionEntity::getUpdatedAt, now));
        return toAction(entity);
    }

    @Override
    public long insertPending(long userId, String currency, String exceptionType, String detail) {
        LocalDateTime now = utcNow();
        WalletExceptionEntity entity = new WalletExceptionEntity();
        entity.setExceptionId(idGenerator.nextId());
        entity.setUserId(userId);
        entity.setCurrency(currency);
        entity.setExceptionType(exceptionType);
        entity.setStatus(WalletExceptionStatus.PENDING.code());
        entity.setDetail(detail);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        exceptionMapper.insert(entity);
        return entity.getExceptionId();
    }

    private static WalletExceptionRecord toRecord(WalletExceptionEntity row) {
        return WalletExceptionRecord.builder()
                .exceptionId(row.getExceptionId())
                .userId(row.getUserId())
                .currency(row.getCurrency())
                .exceptionType(row.getExceptionType())
                .status(row.getStatus())
                .detail(row.getDetail())
                .build();
    }

    private static WalletExceptionActionRecord toAction(WalletExceptionActionEntity row) {
        return WalletExceptionActionRecord.builder()
                .actionId(row.getActionId())
                .exceptionId(row.getExceptionId())
                .action(row.getAction())
                .reason(row.getReason())
                .processStatus(row.getProcessStatus())
                .build();
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
