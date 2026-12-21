package com.gameapi.boot.api.web;

import com.gameapi.common.ApiFields;
import com.gameapi.common.ApiResponse;
import com.gameapi.common.UtcTimes;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C-end clock probe used to accept the UTC+0 contract.
 */
@RestController
public class SystemClockController {

    @GetMapping("/api/system/time")
    public ApiResponse<Map<String, String>> time() {
        Map<String, String> data = new LinkedHashMap<>();
        data.put(ApiFields.SERVER_TIME, UtcTimes.nowIso());
        data.put(ApiFields.TIMEZONE, ApiFields.TIMEZONE_UTC0);
        return ApiResponse.ok(data);
    }
}
