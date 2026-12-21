package com.gameapi.user;

/** 紧凑雪花 ID 生成器，用于 {@code user_id}。不只依赖 currentTimeMillis。 */
public final class SnowflakeIdGenerator {

    /** EPOCH_MS。 */
    private static final long EPOCH_MS = 1_704_067_200_000L;

    /** WORKER_BITS。 */
    private static final int WORKER_BITS = 10;

    /** SEQUENCE_BITS。 */
    private static final int SEQUENCE_BITS = 12;

    /** 工作节点编号上限。 */
    private static final long MAX_WORKER_ID = (1L << WORKER_BITS) - 1L;

    /** 序列掩码。 */
    private static final long SEQUENCE_MASK = (1L << SEQUENCE_BITS) - 1L;

    /** WORKER_SHIFT。 */
    private static final int WORKER_SHIFT = SEQUENCE_BITS;

    /** TIMESTAMP_SHIFT。 */
    private static final int TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_BITS;

    /** SEQUENCE_START。 */
    private static final long SEQUENCE_START = 0L;

    /** workerId。 */
    private final long workerId;

    /** lastTimestamp。 */
    private long lastTimestamp = -1L;

    /** sequence。 */
    private long sequence;

    /**
     * 构造 ID 生成器。
     *
     * @param workerId 工作节点编号
     */
    public SnowflakeIdGenerator(long workerId) {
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
            if (sequence == SEQUENCE_START) {
                timestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = SEQUENCE_START;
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
