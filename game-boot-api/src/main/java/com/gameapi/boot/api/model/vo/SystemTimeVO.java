package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 系统时间探测响应。 */
@Getter
@Builder
public class SystemTimeVO {

    /** UTC+0 服务器时间。 */
    private final String serverTime;

    /** 时区标识。 */
    private final String timezone;
}
