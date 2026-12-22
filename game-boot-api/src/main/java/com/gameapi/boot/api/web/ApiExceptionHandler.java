package com.gameapi.boot.api.web;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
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
                .body(ApiResponse.error(ApiCodes.NOT_FOUND, ApiMessages.NOT_FOUND.text()));
    }

    /**
     * 处理不支持的 HTTP 方法。
     *
     * @param ex 方法不支持异常
     * @return 405 信封
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethod(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ApiResponse.error(ApiCodes.METHOD_NOT_ALLOWED, ApiMessages.METHOD_NOT_ALLOWED.text()));
    }

    /**
     * 处理不支持的媒体类型。
     *
     * @param ex 媒体类型不支持异常
     * @return 415 信封
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMedia(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ApiResponse.error(ApiCodes.UNSUPPORTED_MEDIA_TYPE, ApiMessages.UNSUPPORTED_MEDIA_TYPE.text()));
    }

    /**
     * 处理参数校验失败，返回具体字段名与原因。
     *
     * @param ex 校验异常
     * @return 400 信封
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(ApiErrorSupport::fieldMessage)
                .collect(Collectors.joining("; "));
        if (message.isBlank()) {
            message = ApiMessages.BAD_REQUEST.text();
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(ApiCodes.BAD_REQUEST, message));
    }

    /**
     * 处理客户端输入错误。
     *
     * @param ex 输入异常
     * @return 400 信封
     */
    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        ConstraintViolationException.class,
        MethodArgumentTypeMismatchException.class,
        IllegalArgumentException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(Exception ex) {
        String message = ApiMessages.BAD_REQUEST.text();
        if (ex instanceof MethodArgumentTypeMismatchException mismatch && mismatch.getName() != null) {
            message = mismatch.getName() + ": " + ApiMessages.BAD_REQUEST.text();
        } else if (ex instanceof ConstraintViolationException violation) {
            message = violation.getConstraintViolations().stream()
                    .map(item -> item.getPropertyPath() + ": " + item.getMessage())
                    .collect(Collectors.joining("; "));
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(ApiCodes.BAD_REQUEST, message));
    }

    /**
     * 处理唯一键冲突。
     *
     * @param ex 冲突异常
     * @return 409 信封
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(DuplicateKeyException ex) {
        return ApiErrorSupport.conflict();
    }

    /**
     * 处理数据完整性异常。仅重复键返回 409。
     *
     * @param ex 完整性异常
     * @return 409 或 400 信封
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleIntegrity(DataIntegrityViolationException ex) {
        if (ApiErrorSupport.duplicateKey(ex)) {
            return ApiErrorSupport.conflict();
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text()));
    }

    /**
     * 兜底未预期异常。必须记录完整堆栈并保留 cause。
     *
     * @param ex 未预期异常
     * @return 500 或冲突信封
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnknown(Exception ex) {
        if (ApiErrorSupport.duplicateKey(ex)) {
            return ApiErrorSupport.conflict();
        }
        log.error("unhandled exception", ex);
        return ResponseEntity.internalServerError()
                .body(ApiResponse.error(ApiCodes.INTERNAL_ERROR, ApiMessages.INTERNAL_ERROR.text()));
    }
}
