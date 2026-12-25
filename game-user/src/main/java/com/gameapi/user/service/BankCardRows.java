package com.gameapi.user.service;

import com.gameapi.user.enums.BankReplaceStatus;
import com.gameapi.user.model.dto.BankCardInsertDTO;
import com.gameapi.user.model.dto.BankCardRecordDTO;
import com.gameapi.user.model.dto.BankCardReplaceInsertDTO;
import com.gameapi.user.model.dto.BankCardReplaceRecordDTO;
import com.gameapi.user.model.entity.UserBankCardEntity;
import com.gameapi.user.model.entity.UserBankCardReplaceEntity;
import java.time.LocalDateTime;

/** 银行卡实体与展示记录互转。 */
public final class BankCardRows {

    private BankCardRows() {
        // 禁止实例化。
    }

    /**
     * 把首次绑定材料转成落库实体。
     *
     * @param insert 绑定材料
     * @param now UTC 时间
     * @return 银行卡实体
     */
    public static UserBankCardEntity toCardEntity(BankCardInsertDTO insert, LocalDateTime now) {
        UserBankCardEntity entity = new UserBankCardEntity();
        entity.setBankCardId(insert.getBankCardId());
        entity.setUserId(insert.getUserId());
        entity.setHolderCipher(insert.getHolderCipher());
        entity.setHolderMasked(insert.getHolderMasked());
        entity.setBankName(insert.getBankName());
        entity.setRoutingCipher(insert.getRoutingCipher());
        entity.setRoutingLast4(insert.getRoutingLast4());
        entity.setAccountCipher(insert.getAccountCipher());
        entity.setAccountLast4(insert.getAccountLast4());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        return entity;
    }

    /**
     * 把更换申请材料转成落库实体。
     *
     * @param insert 更换材料
     * @param now UTC 时间
     * @return 更换申请实体
     */
    public static UserBankCardReplaceEntity toReplaceEntity(BankCardReplaceInsertDTO insert, LocalDateTime now) {
        UserBankCardReplaceEntity entity = new UserBankCardReplaceEntity();
        entity.setReplaceId(insert.getReplaceId());
        entity.setUserId(insert.getUserId());
        entity.setBankCardId(insert.getBankCardId());
        entity.setReason(insert.getReason());
        entity.setStatus(BankReplaceStatus.REVIEWING.name());
        entity.setPendingUserId(insert.getUserId());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        return entity;
    }

    /**
     * 把银行卡实体转成不含密文的展示记录。
     *
     * @param entity 银行卡实体
     * @return 展示记录
     */
    public static BankCardRecordDTO toCard(UserBankCardEntity entity) {
        return BankCardRecordDTO.builder()
                .bankCardId(entity.getBankCardId())
                .userId(entity.getUserId())
                .holderMasked(entity.getHolderMasked())
                .bankName(entity.getBankName())
                .routingLast4(entity.getRoutingLast4())
                .accountLast4(entity.getAccountLast4())
                .build();
    }

    /**
     * 把更换申请实体转成记录。
     *
     * @param entity 更换申请实体
     * @return 申请记录
     */
    public static BankCardReplaceRecordDTO toReplace(UserBankCardReplaceEntity entity) {
        return BankCardReplaceRecordDTO.builder()
                .replaceId(entity.getReplaceId())
                .userId(entity.getUserId())
                .bankCardId(entity.getBankCardId())
                .status(entity.getStatus())
                .build();
    }
}
