package com.gameapi.common.model.dto;

import com.gameapi.common.enums.ApiCode;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.util.UtcTimes;
import lombok.Getter;

/**
 * 统一 JSON 信封。{@code serverTime} 始终为 UTC+0。
 *
 * @param <T> 业务数据类型
 */
@Getter
public final class ApiResponse<T> {

    /** 成功提示。 */
    public static final String SUCCESS_MESSAGE = "success";

    /** 业务结果码。 */
    private final String code;

    /** 提示信息。 */
    private final String message;

    /** 业务数据。 */
    private final T data;

    /** UTC+0 服务器时间。 */
    private final String serverTime;

    /**
     * 构造统一信封。
     *
     * @param code 业务结果码
     * @param message 提示信息
     * @param data 业务数据
     * @param serverTime UTC+0 服务器时间
     */
    public ApiResponse(String code, String message, T data, String serverTime) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.serverTime = serverTime;
    }

    /**
     * 构造成功响应。
     *
     * @param data 业务数据
     * @param <T> 业务数据类型
     * @return 成功信封
     */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(ApiCodes.OK.name(), SUCCESS_MESSAGE, data, UtcTimes.nowIso());
    }

    /**
     * 构造失败响应。
     *
     * @param code 业务结果码
     * @param message 提示信息
     * @param <T> 业务数据类型
     * @return 失败信封
     */
    public static <T> ApiResponse<T> error(ApiCode code, String message) {
        return new ApiResponse<>(code.name(), message, null, UtcTimes.nowIso());
    }
}
