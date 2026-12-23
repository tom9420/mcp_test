package com.gameapi.user.service;

import com.gameapi.user.model.dto.PasswordLockRecordDTO;

/** 在行锁内改写密码锁定状态。 */
@FunctionalInterface
public interface PasswordLockMutator {

    /**
     * 根据当前锁定行计算下一状态。
     *
     * @param current 当前锁定行，可能是新建的空行
     * @return 下一锁定行
     */
    PasswordLockRecordDTO apply(PasswordLockRecordDTO current);
}
