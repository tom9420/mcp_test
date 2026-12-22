package com.gameapi.wallet.service;

/** 钱包流水与幂等单 ID 生成器。worker-id 必须由外部配置提供。 */
public final class WalletIdGenerator {

    private static final long EPOCH_MS = 1_704_067_200_000L;

    private static final int WORKER_BITS = 10;

    private static final int SEQUENCE_BITS = 12;

    private static final long MAX_WORKER_ID = (1L << WORKER_BITS) - 1L;

    private static final long SEQUENCE_MASK = (1L << SEQUENCE_BITS) - 1L;

    private static final int WORKER_SHIFT = SEQUENCE_BITS;

    private static final int TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_BITS;

    private static final long EMPTY_SEQUENCE = 0L;

    private final long workerId;

    private long lastTimestamp = -1L;

    private long sequence;

    /**
     * 构造 ID 生成器。
     *
     * @param workerId 工作节点编号
     */
    public WalletIdGenerator(long workerId) {
        if (workerId < 0L || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException("workerId out of range");
        }
        this.workerId = workerId;
    }

    /**
     * 生成下一个 ID。
     *
     * @return 新 ID
     */
    public synchronized long nextId() {
        long timestamp = System.currentTimeMillis();
        if (timestamp < lastTimestamp) {
            throw new IllegalStateException("clock moved backwards");
        }
        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1L) & SEQUENCE_MASK;
            if (sequence == EMPTY_SEQUENCE) {
                timestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }
        lastTimestamp = timestamp;
        return ((timestamp - EPOCH_MS) << TIMESTAMP_SHIFT) | (workerId << WORKER_SHIFT) | sequence;
    }

    private static long waitNextMillis(long last) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= last) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
