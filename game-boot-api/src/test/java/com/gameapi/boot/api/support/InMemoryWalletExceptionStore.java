package com.gameapi.boot.api.support;

import com.gameapi.admin.enums.WalletExceptionStatus;
import com.gameapi.admin.model.dto.WalletExceptionActionRecord;
import com.gameapi.admin.model.dto.WalletExceptionQuery;
import com.gameapi.admin.model.dto.WalletExceptionRecord;
import com.gameapi.admin.service.WalletExceptionStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/** 测试用内存异常队列存储。 */
public final class InMemoryWalletExceptionStore implements WalletExceptionStore {

    private static final String PROCESS_DONE = "PROCESSED";

    private final Map<Long, WalletExceptionRecord> rows = new ConcurrentHashMap<>();
    private final Map<String, WalletExceptionActionRecord> actions = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong(1L);

    /** 清空队列，避免用例互相污染。 */
    public void reset() {
        rows.clear();
        actions.clear();
    }

    @Override
    public List<WalletExceptionRecord> list(WalletExceptionQuery query) {
        List<WalletExceptionRecord> matched = new ArrayList<>();
        for (WalletExceptionRecord row : rows.values()) {
            if (matches(row, query)) {
                matched.add(row);
            }
        }
        matched.sort(Comparator.comparingLong(WalletExceptionRecord::getExceptionId));
        int end = Math.min(query.getPageSize(), matched.size());
        return List.copyOf(matched.subList(0, end));
    }

    @Override
    public Optional<WalletExceptionRecord> findById(long exceptionId) {
        return Optional.ofNullable(rows.get(exceptionId));
    }

    @Override
    public Optional<WalletExceptionActionRecord> findAction(long exceptionId, String action) {
        return Optional.ofNullable(actions.get(actionKey(exceptionId, action)));
    }

    @Override
    public synchronized <T> T inProcessLock(long exceptionId, Supplier<T> action) {
        return action.get();
    }

    @Override
    public synchronized WalletExceptionActionRecord appendAction(
            long exceptionId, String action, String reason, long operatorId) {
        WalletExceptionActionRecord existing = actions.get(actionKey(exceptionId, action));
        if (existing != null) {
            return existing;
        }
        WalletExceptionActionRecord saved = WalletExceptionActionRecord.builder()
                .actionId(ids.getAndIncrement())
                .exceptionId(exceptionId)
                .action(action)
                .reason(reason)
                .processStatus(PROCESS_DONE)
                .build();
        actions.put(actionKey(exceptionId, action), saved);
        WalletExceptionRecord current = rows.get(exceptionId);
        rows.put(
                exceptionId,
                WalletExceptionRecord.builder()
                        .exceptionId(current.getExceptionId())
                        .userId(current.getUserId())
                        .currency(current.getCurrency())
                        .exceptionType(current.getExceptionType())
                        .status(WalletExceptionStatus.PROCESSED.code())
                        .detail(current.getDetail())
                        .build());
        return saved;
    }

    @Override
    public long insertPending(long userId, String currency, String exceptionType, String detail) {
        long exceptionId = ids.getAndIncrement();
        rows.put(
                exceptionId,
                WalletExceptionRecord.builder()
                        .exceptionId(exceptionId)
                        .userId(userId)
                        .currency(currency)
                        .exceptionType(exceptionType)
                        .status(WalletExceptionStatus.PENDING.code())
                        .detail(detail)
                        .build());
        return exceptionId;
    }

    /**
     * 返回处理记录条数。
     *
     * @param exceptionId 异常单号
     * @return 条数
     */
    public int actionCount(long exceptionId) {
        int count = 0;
        for (WalletExceptionActionRecord row : actions.values()) {
            if (row.getExceptionId() == exceptionId) {
                count++;
            }
        }
        return count;
    }

    private static boolean matches(WalletExceptionRecord row, WalletExceptionQuery query) {
        if (query.getLastId() != null && row.getExceptionId() <= query.getLastId()) {
            return false;
        }
        if (query.getStatus() != null && row.getStatus() != query.getStatus()) {
            return false;
        }
        return query.getUserId() == null || row.getUserId() == query.getUserId();
    }

    private static String actionKey(long exceptionId, String action) {
        return exceptionId + ":" + action;
    }
}
