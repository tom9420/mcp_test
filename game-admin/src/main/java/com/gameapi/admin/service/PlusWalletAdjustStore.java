package com.gameapi.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.gameapi.admin.enums.WalletAdjustStatus;
import com.gameapi.admin.mapper.WalletAdjustMapper;
import com.gameapi.admin.model.dto.WalletAdjustInsert;
import com.gameapi.admin.model.dto.WalletAdjustRecord;
import com.gameapi.admin.model.entity.WalletAdjustEntity;
import com.gameapi.common.util.UtcTimes;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;

/** 通过 MyBatis-Plus 持久化人工调账单。 */
public final class PlusWalletAdjustStore implements WalletAdjustStore {

    private final WalletAdjustMapper walletAdjustMapper;

    /**
     * 构造调账存储。
     *
     * @param walletAdjustMapper 调账 Mapper
     */
    public PlusWalletAdjustStore(WalletAdjustMapper walletAdjustMapper) {
        this.walletAdjustMapper = walletAdjustMapper;
    }

    @Override
    public Optional<WalletAdjustRecord> findByIdemKey(String idemKey) {
        WalletAdjustEntity row = walletAdjustMapper.selectOne(new LambdaQueryWrapper<WalletAdjustEntity>()
                .eq(WalletAdjustEntity::getIdemKey, idemKey)
                .select(
                        WalletAdjustEntity::getAdjustId,
                        WalletAdjustEntity::getUserId,
                        WalletAdjustEntity::getCurrency,
                        WalletAdjustEntity::getAction,
                        WalletAdjustEntity::getAmount,
                        WalletAdjustEntity::getReason,
                        WalletAdjustEntity::getStatus,
                        WalletAdjustEntity::getOperatorId,
                        WalletAdjustEntity::getHoldId,
                        WalletAdjustEntity::getLedgerId,
                        WalletAdjustEntity::getIdemKey,
                        WalletAdjustEntity::getFundsIdemKey));
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(toRecord(row));
    }

    @Override
    public boolean insertProcessing(WalletAdjustInsert insert) {
        try {
            walletAdjustMapper.insert(toEntity(insert));
            return true;
        } catch (DataAccessException ex) {
            if (duplicate(ex)) {
                return false;
            }
            throw ex;
        }
    }

    @Override
    public void markSuccess(long adjustId, Long holdId, Long ledgerId) {
        walletAdjustMapper.update(
                null,
                new LambdaUpdateWrapper<WalletAdjustEntity>()
                        .eq(WalletAdjustEntity::getAdjustId, adjustId)
                        .set(WalletAdjustEntity::getStatus, WalletAdjustStatus.SUCCESS.code())
                        .set(WalletAdjustEntity::getHoldId, holdId)
                        .set(WalletAdjustEntity::getLedgerId, ledgerId)
                        .set(WalletAdjustEntity::getUpdatedAt, utcNow()));
    }

    @Override
    public void markFailed(long adjustId) {
        walletAdjustMapper.update(
                null,
                new LambdaUpdateWrapper<WalletAdjustEntity>()
                        .eq(WalletAdjustEntity::getAdjustId, adjustId)
                        .eq(WalletAdjustEntity::getStatus, WalletAdjustStatus.PROCESSING.code())
                        .set(WalletAdjustEntity::getStatus, WalletAdjustStatus.FAILED.code())
                        .set(WalletAdjustEntity::getUpdatedAt, utcNow()));
    }

    private static WalletAdjustEntity toEntity(WalletAdjustInsert insert) {
        LocalDateTime now = utcNow();
        WalletAdjustEntity entity = new WalletAdjustEntity();
        entity.setAdjustId(insert.getAdjustId());
        entity.setUserId(insert.getUserId());
        entity.setCurrency(insert.getCurrency());
        entity.setAction(insert.getAction());
        entity.setAmount(insert.getAmount());
        entity.setReason(insert.getReason());
        entity.setStatus(WalletAdjustStatus.PROCESSING.code());
        entity.setOperatorId(insert.getOperatorId());
        entity.setHoldId(insert.getHoldId());
        entity.setIdemKey(insert.getIdemKey());
        entity.setFundsIdemKey(insert.getFundsIdemKey());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        return entity;
    }

    private static WalletAdjustRecord toRecord(WalletAdjustEntity row) {
        return WalletAdjustRecord.builder()
                .adjustId(row.getAdjustId())
                .userId(row.getUserId())
                .currency(row.getCurrency())
                .action(row.getAction())
                .amount(row.getAmount())
                .reason(row.getReason())
                .status(row.getStatus())
                .operatorId(row.getOperatorId())
                .holdId(row.getHoldId())
                .ledgerId(row.getLedgerId())
                .idemKey(row.getIdemKey())
                .fundsIdemKey(row.getFundsIdemKey())
                .build();
    }

    private static boolean duplicate(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof DuplicateKeyException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
