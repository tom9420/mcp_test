package com.gameapi.user.service;

import com.gameapi.user.model.dto.BankCardInsertDTO;
import com.gameapi.user.model.dto.BankCardRecordDTO;
import com.gameapi.user.model.dto.BankCardReplaceInsertDTO;
import com.gameapi.user.model.dto.BankCardReplaceRecordDTO;
import java.util.Optional;

/** 用户银行卡与更换申请存储。 */
public interface BankCardStore {

    /**
     * 按用户读取当前卡展示列。
     *
     * @param userId 用户 ID
     * @return 当前卡
     */
    Optional<BankCardRecordDTO> findCardByUserId(long userId);

    /**
     * 按用户读取审核中更换申请。
     *
     * @param userId 用户 ID
     * @return 待审申请
     */
    Optional<BankCardReplaceRecordDTO> findPendingReplace(long userId);

    /**
     * 插入当前卡。同一用户已有卡时抛出唯一键冲突。
     *
     * @param insert 落库材料
     */
    void insertCard(BankCardInsertDTO insert);

    /**
     * 锁定当前卡并写入更换申请。
     *
     * @param insert 申请材料
     * @return 写入后的申请
     */
    BankCardReplaceRecordDTO insertReplace(BankCardReplaceInsertDTO insert);
}
