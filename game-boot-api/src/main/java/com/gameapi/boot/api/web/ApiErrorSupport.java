package com.gameapi.boot.api.web;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.model.dto.ApiResponse;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;

/** 异常信封的共用组装逻辑。 */
final class ApiErrorSupport {

    private static final String DUPLICATE_TOKEN = "Duplicate";
    private static final String MYSQL_DUPLICATE_CODE = "1062";

    private ApiErrorSupport() {
        // 禁止实例化。
    }

    /**
     * 构造 409 冲突信封。
     *
     * @return 冲突响应
     */
    static ResponseEntity<ApiResponse<Void>> conflict() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ApiCodes.CONFLICT, ApiMessages.CONFLICT.text()));
    }

    /**
     * 把字段校验错误格式化为 {@code field: reason}。
     *
     * @param error 字段错误
     * @return 字段说明
     */
    static String fieldMessage(FieldError error) {
        String reason = error.getDefaultMessage() == null ? ApiMessages.BAD_REQUEST.text() : error.getDefaultMessage();
        return error.getField() + ": " + reason;
    }

    /**
     * 判断异常链是否为唯一键冲突。
     *
     * @param error 原始异常
     * @return 重复键时为 true
     */
    static boolean duplicateKey(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof DuplicateKeyException) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && (message.contains(DUPLICATE_TOKEN) || message.contains(MYSQL_DUPLICATE_CODE))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
