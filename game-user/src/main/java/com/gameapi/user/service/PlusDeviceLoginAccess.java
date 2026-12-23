package com.gameapi.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.login.mapper.UserDeviceMapper;
import com.gameapi.user.model.dto.DeviceLoginCommandDTO;
import com.gameapi.user.model.entity.UserDeviceEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

/** 登录设备的单表写入。 */
final class PlusDeviceLoginAccess {

    private final UserDeviceMapper deviceMapper;
    private final TransactionTemplate transactionTemplate;

    /**
     * 构造设备访问。
     *
     * @param deviceMapper 设备 Mapper
     * @param transactionTemplate 事务模板
     */
    PlusDeviceLoginAccess(UserDeviceMapper deviceMapper, TransactionTemplate transactionTemplate) {
        this.deviceMapper = deviceMapper;
        this.transactionTemplate = transactionTemplate;
    }

    void upsert(DeviceLoginCommandDTO command) {
        transactionTemplate.executeWithoutResult(status -> writeDevice(command));
    }

    private void writeDevice(DeviceLoginCommandDTO command) {
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        UserDeviceEntity existing = deviceMapper.selectOne(deviceQuery(command));
        if (existing == null) {
            insertDevice(command, now);
            return;
        }
        touchDevice(existing.getId(), command.getPlatform(), now);
    }

    private void insertDevice(DeviceLoginCommandDTO command, LocalDateTime now) {
        UserDeviceEntity row = new UserDeviceEntity();
        row.setUserId(command.getUserId());
        row.setDeviceId(command.getDeviceId());
        row.setPlatform(command.getPlatform());
        row.setLastLoginAt(now);
        row.setCreatedAt(now);
        try {
            deviceMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            UserDeviceEntity raced = deviceMapper.selectOne(deviceQuery(command));
            if (raced == null) {
                throw ex;
            }
            touchDevice(raced.getId(), command.getPlatform(), now);
        }
    }

    private void touchDevice(long id, String platform, LocalDateTime now) {
        LambdaUpdateWrapper<UserDeviceEntity> update = new LambdaUpdateWrapper<>();
        update.eq(UserDeviceEntity::getId, id)
                .set(UserDeviceEntity::getPlatform, platform)
                .set(UserDeviceEntity::getLastLoginAt, now);
        deviceMapper.update(null, update);
    }

    private static LambdaQueryWrapper<UserDeviceEntity> deviceQuery(DeviceLoginCommandDTO command) {
        LambdaQueryWrapper<UserDeviceEntity> query = new LambdaQueryWrapper<>();
        query.select(UserDeviceEntity::getId, UserDeviceEntity::getUserId, UserDeviceEntity::getDeviceId)
                .eq(UserDeviceEntity::getUserId, command.getUserId())
                .eq(UserDeviceEntity::getDeviceId, command.getDeviceId());
        return query;
    }
}
