package com.gameapi.user.service;

import com.gameapi.user.model.dto.AdminUserAccountRowDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.model.entity.UserOauthBindingEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 后台用户列表的批量分组。 */
final class AdminUserGroups {

    private AdminUserGroups() {
        // 禁止实例化。
    }

    static Map<Long, List<UserRestrictionRecordDTO>> restrictions(List<UserRestrictionRecordDTO> records) {
        Map<Long, List<UserRestrictionRecordDTO>> grouped = new HashMap<>();
        for (UserRestrictionRecordDTO record : records) {
            appendRestriction(grouped, record);
        }
        return grouped;
    }

    static List<Long> userIds(List<AdminUserAccountRowDTO> rows) {
        List<Long> ids = new ArrayList<>(rows.size());
        for (AdminUserAccountRowDTO row : rows) {
            ids.add(row.getUserId());
        }
        return ids;
    }

    static void appendProvider(Map<Long, List<String>> grouped, UserOauthBindingEntity row) {
        long userId = row.getUserId();
        List<String> bucket = grouped.get(userId);
        if (bucket == null) {
            bucket = newProviderBucket();
            grouped.put(userId, bucket);
        }
        bucket.add(row.getProvider());
    }

    private static void appendRestriction(
            Map<Long, List<UserRestrictionRecordDTO>> grouped, UserRestrictionRecordDTO record) {
        long userId = record.getUserId();
        List<UserRestrictionRecordDTO> bucket = grouped.get(userId);
        if (bucket == null) {
            bucket = newRestrictionBucket();
            grouped.put(userId, bucket);
        }
        bucket.add(record);
    }

    private static List<UserRestrictionRecordDTO> newRestrictionBucket() {
        return new ArrayList<>();
    }

    private static List<String> newProviderBucket() {
        return new ArrayList<>();
    }
}
