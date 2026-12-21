package com.gameapi.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** 映射到统一 JSON 信封的业务失败。 */
@Getter
public class ApiException extends RuntimeException {

    /** serialVersionUID。 */
    private static final long serialVersionUID = 1L;

    /** 业务结果码。 */
    private final ApiCodes code;

    /** HTTP 状态。 */
    private final HttpStatus httpStatus;

    /**
     * 构造业务异常。
     *
     * @param code 业务结果码
     * @param message 对外错误说明
     * @param httpStatus HTTP 状态
     */
    public ApiException(ApiCodes code, String message, HttpStatus httpStatus) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }
}
