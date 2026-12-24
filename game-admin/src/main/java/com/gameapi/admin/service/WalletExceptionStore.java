package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.WalletExceptionActionRecord;
import com.gameapi.admin.model.dto.WalletExceptionQuery;
import com.gameapi.admin.model.dto.WalletExceptionRecord;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** 异常账务队列存储。 */
public interface WalletExceptionStore {

    /**
     * 按游标查询异常队列。
     *
     * @param query 查询条件
     * @return 异常行
     */
    List<WalletExceptionRecord> list(WalletExceptionQuery query);

    /**
     * 按主键读取异常行。
     *
     * @param exceptionId 异常单号
     * @return 异常行
     */
    Optional<WalletExceptionRecord> findById(long exceptionId);

    /**
     * 读取同一异常同一动作的处理记录。
     *
     * @param exceptionId 异常单号
     * @param action 处理动作
     * @return 处理记录
     */
    Optional<WalletExceptionActionRecord> findAction(long exceptionId, String action);

    /**
     * 在异常行锁与同一事务内执行处理动作。
     *
     * @param exceptionId 异常单号
     * @param action 锁内动作
     * @param <T> 返回类型
     * @return 动作结果
     */
    <T> T inProcessLock(long exceptionId, Supplier<T> action);

    /**
     * 追加处理记录并把队列标为已处理。
     *
     * @param exceptionId 异常单号
     * @param action 处理动作
     * @param reason 原因
     * @param operatorId 操作员 ID
     * @return 处理记录
     */
    WalletExceptionActionRecord appendAction(long exceptionId, String action, String reason, long operatorId);

    /**
     * 测试用内部造数，插入待处理异常。
     *
     * @param userId 用户 ID
     * @param currency 币种
     * @param exceptionType 异常类型
     * @param detail 详情
     * @return 异常单号
     */
    long insertPending(long userId, String currency, String exceptionType, String detail);
}
