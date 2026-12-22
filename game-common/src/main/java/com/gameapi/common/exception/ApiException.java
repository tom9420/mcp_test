package com.gameapi.common.exception;

import com.gameapi.common.enums.ApiCodes;
import lombok.Getter;

/** 映射到统一 JSON 信封的业务失败。HTTP 状态用整型保存，避免公共模块依赖 Spring Web。 */
@Getter
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务结果码。 */
    private final ApiCodes code;

    /** HTTP 状态码。 */
    private final int httpStatus;

    /**
     * 构造业务异常。
     *
     * @param code 业务结果码
     * @param message 对外错误说明
     * @param httpStatus HTTP 状态码
     */
    public ApiException(ApiCodes code, String message, int httpStatus) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }
}
