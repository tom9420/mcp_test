package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 异常账务队列行。 */
@Getter
@Setter
@TableName("wallet_exception")
public class WalletExceptionEntity {

    /** 异常单号。 */
    @TableId(value = "exception_id", type = IdType.INPUT)
    private Long exceptionId;

    /** 用户 ID。 */
    private Long userId;

    /** 币种。 */
    private String currency;

    /** 异常类型。 */
    private String exceptionType;

    /** 状态。 */
    private Integer status;

    /** 详情。 */
    private String detail;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
