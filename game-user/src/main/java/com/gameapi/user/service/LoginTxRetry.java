package com.gameapi.user.service;

import java.util.function.Supplier;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DeadlockLoserDataAccessException;

/** 登录写路径遇到死锁时的有限重试。 */
final class LoginTxRetry {

    private static final int MAX_ATTEMPTS = 3;

    private LoginTxRetry() {
        // 禁止实例化。
    }

    /**
     * 执行事务，死锁时最多再试两次。
     *
     * @param action 事务动作
     * @param <T> 返回类型
     * @return 事务结果
     */
    static <T> T call(Supplier<T> action) {
        int attempt = 0;
        while (true) {
            try {
                return action.get();
            } catch (DeadlockLoserDataAccessException | CannotAcquireLockException ex) {
                attempt++;
                if (attempt >= MAX_ATTEMPTS) {
                    throw ex;
                }
            }
        }
    }

    /**
     * 无返回值事务重试。
     *
     * @param action 事务动作
     */
    static void run(Runnable action) {
        call(() -> {
            action.run();
            return Boolean.TRUE;
        });
    }
}
