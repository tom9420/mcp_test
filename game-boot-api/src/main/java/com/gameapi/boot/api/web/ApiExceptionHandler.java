package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiMessages;
import com.gameapi.common.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** 将业务失败映射为统一 JSON 信封。 */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * 处理业务异常。
     *
     * @param ex 业务异常
     * @return 对应状态的信封
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApi(ApiException ex) {
        return ResponseEntity.status(ex.getHttpStatus()).body(ApiResponse.error(ex.getCode(), ex.getMessage()));
    }

    /**
     * 处理未匹配路由。
     *
     * @param ex 未找到资源异常
     * @return 404 信封
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissing(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ApiCodes.BAD_REQUEST, ApiMessages.NOT_FOUND.text()));
    }

    /**
     * 处理客户端输入错误。
     *
     * @param ex 输入异常
     * @return 400 信封
     */
    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MethodArgumentNotValidException.class,
        ConstraintViolationException.class,
        MethodArgumentTypeMismatchException.class,
        IllegalArgumentException.class,
        NumberFormatException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text()));
    }

    /**
     * 处理唯一键或完整性冲突。
     *
     * @param ex 冲突异常
     * @return 409 信封
     */
    @ExceptionHandler({DuplicateKeyException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiResponse<Void>> handleConflict(Exception ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ApiCodes.CONFLICT, ApiMessages.CONFLICT.text()));
    }

    /**
     * 兜底未预期异常。必须记录完整堆栈并保留 cause。
     *
     * @param ex 未预期异常
     * @return 500 或冲突信封
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnknown(Exception ex) {
        if (isDuplicateKey(ex)) {
            return handleConflict(ex);
        }
        log.error("unhandled exception", ex);
        return ResponseEntity.internalServerError()
                .body(ApiResponse.error(ApiCodes.INTERNAL_ERROR, ApiMessages.INTERNAL_ERROR.text()));
    }

    private static boolean isDuplicateKey(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof DuplicateKeyException || current instanceof DataIntegrityViolationException) {
                return true;
            }
            String name = current.getClass().getName();
            if (name.endsWith("SQLIntegrityConstraintViolationException")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
