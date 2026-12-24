package com.gameapi.user.service;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.login.mapper.UserDeviceMapper;
import com.gameapi.user.model.dto.DeviceLoginCommandDTO;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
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
        LoginTxRetry.run(() -> transactionTemplate.executeWithoutResult(status -> writeDevice(command)));
    }

    private void writeDevice(DeviceLoginCommandDTO command) {
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        deviceMapper.upsertLogin(command.getUserId(), command.getDeviceId(), command.getPlatform(), now);
    }
}
