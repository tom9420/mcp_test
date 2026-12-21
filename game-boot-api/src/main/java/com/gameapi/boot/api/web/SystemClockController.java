package com.gameapi.boot.api.web;

import com.gameapi.common.ApiMessages;
import com.gameapi.common.ApiResponse;
import com.gameapi.common.UtcTimes;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** C 端时钟探测，用于验收 UTC+0 约定。 */
@RestController
public class SystemClockController {

    /**
     * 返回 UTC+0 服务器时间。
     *
     * @return 系统时间
     */
    @GetMapping("/api/system/time")
    public ApiResponse<SystemTimeVO> time() {
        return ApiResponse.ok(SystemTimeVO.builder()
                .serverTime(UtcTimes.nowIso())
                .timezone(ApiMessages.TIMEZONE_UTC0.text())
                .build());
    }
}
