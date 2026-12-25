package com.gameapi.boot.api.support;

import com.gameapi.user.enums.BankReplaceStatus;
import com.gameapi.user.model.dto.BankCardInsertDTO;
import com.gameapi.user.model.dto.BankCardRecordDTO;
import com.gameapi.user.model.dto.BankCardReplaceInsertDTO;
import com.gameapi.user.model.dto.BankCardReplaceRecordDTO;
import com.gameapi.user.service.BankCardFaults;
import com.gameapi.user.service.BankCardStore;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** 接口测试用内存绑卡存储。 */
public final class InMemoryBankCardStore implements BankCardStore {

    private final Map<Long, BankCardRecordDTO> cardsByUser = new ConcurrentHashMap<>();

    private final Map<Long, BankCardReplaceRecordDTO> pendingByUser = new ConcurrentHashMap<>();

    /**
     * 清空内存数据。
     */
    public void reset() {
        cardsByUser.clear();
        pendingByUser.clear();
    }

    @Override
    public Optional<BankCardRecordDTO> findCardByUserId(long userId) {
        return Optional.ofNullable(cardsByUser.get(userId));
    }

    @Override
    public Optional<BankCardReplaceRecordDTO> findPendingReplace(long userId) {
        return Optional.ofNullable(pendingByUser.get(userId));
    }

    @Override
    public void insertCard(BankCardInsertDTO insert) {
        BankCardRecordDTO record = BankCardRecordDTO.builder()
                .bankCardId(insert.getBankCardId())
                .userId(insert.getUserId())
                .holderMasked(insert.getHolderMasked())
                .bankName(insert.getBankName())
                .routingLast4(insert.getRoutingLast4())
                .accountLast4(insert.getAccountLast4())
                .build();
        BankCardRecordDTO existing = cardsByUser.putIfAbsent(insert.getUserId(), record);
        if (existing != null) {
            throw BankCardFaults.alreadyBound();
        }
    }

    @Override
    public synchronized BankCardReplaceRecordDTO insertReplace(BankCardReplaceInsertDTO insert) {
        BankCardRecordDTO card = cardsByUser.get(insert.getUserId());
        if (card == null) {
            throw BankCardFaults.notBound();
        }
        if (card.getBankCardId() != insert.getBankCardId()) {
            throw BankCardFaults.notFound();
        }
        if (pendingByUser.containsKey(insert.getUserId())) {
            throw BankCardFaults.replacePending();
        }
        BankCardReplaceRecordDTO created = BankCardReplaceRecordDTO.builder()
                .replaceId(insert.getReplaceId())
                .userId(insert.getUserId())
                .bankCardId(insert.getBankCardId())
                .status(BankReplaceStatus.REVIEWING.name())
                .build();
        pendingByUser.put(insert.getUserId(), created);
        return created;
    }
}
