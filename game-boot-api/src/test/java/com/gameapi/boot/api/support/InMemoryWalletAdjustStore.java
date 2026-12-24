package com.gameapi.boot.api.support;

import com.gameapi.admin.enums.WalletAdjustStatus;
import com.gameapi.admin.model.dto.WalletAdjustInsert;
import com.gameapi.admin.model.dto.WalletAdjustRecord;
import com.gameapi.admin.service.WalletAdjustStore;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** 测试用内存调账单存储。 */
public final class InMemoryWalletAdjustStore implements WalletAdjustStore {

    private final Map<String, WalletAdjustRecord> byIdem = new ConcurrentHashMap<>();
    private final Map<Long, WalletAdjustRecord> byId = new ConcurrentHashMap<>();

    /** 清空调账单，避免用例互相污染。 */
    public void reset() {
        byIdem.clear();
        byId.clear();
    }

    @Override
    public Optional<WalletAdjustRecord> findByIdemKey(String idemKey) {
        return Optional.ofNullable(byIdem.get(idemKey));
    }

    @Override
    public synchronized boolean insertProcessing(WalletAdjustInsert insert) {
        if (byIdem.containsKey(insert.getIdemKey())) {
            return false;
        }
        WalletAdjustRecord record = WalletAdjustRecord.builder()
                .adjustId(insert.getAdjustId())
                .userId(insert.getUserId())
                .currency(insert.getCurrency())
                .action(insert.getAction())
                .amount(insert.getAmount())
                .reason(insert.getReason())
                .status(WalletAdjustStatus.PROCESSING.code())
                .operatorId(insert.getOperatorId())
                .holdId(insert.getHoldId())
                .idemKey(insert.getIdemKey())
                .fundsIdemKey(insert.getFundsIdemKey())
                .build();
        byIdem.put(insert.getIdemKey(), record);
        byId.put(insert.getAdjustId(), record);
        return true;
    }

    @Override
    public synchronized void markSuccess(long adjustId, Long holdId, Long ledgerId) {
        replace(adjustId, WalletAdjustStatus.SUCCESS.code(), holdId, ledgerId);
    }

    @Override
    public synchronized void markFailed(long adjustId) {
        WalletAdjustRecord current = byId.get(adjustId);
        if (current == null || current.getStatus() != WalletAdjustStatus.PROCESSING.code()) {
            return;
        }
        replace(adjustId, WalletAdjustStatus.FAILED.code(), current.getHoldId(), current.getLedgerId());
    }

    private void replace(long adjustId, int status, Long holdId, Long ledgerId) {
        WalletAdjustRecord current = byId.get(adjustId);
        if (current == null) {
            return;
        }
        WalletAdjustRecord updated = WalletAdjustRecord.builder()
                .adjustId(current.getAdjustId())
                .userId(current.getUserId())
                .currency(current.getCurrency())
                .action(current.getAction())
                .amount(current.getAmount())
                .reason(current.getReason())
                .status(status)
                .operatorId(current.getOperatorId())
                .holdId(holdId)
                .ledgerId(ledgerId)
                .idemKey(current.getIdemKey())
                .fundsIdemKey(current.getFundsIdemKey())
                .build();
        byId.put(adjustId, updated);
        byIdem.put(current.getIdemKey(), updated);
    }
}
