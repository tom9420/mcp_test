package com.gameapi.user.service;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.constant.ProfileLimits;
import com.gameapi.user.enums.AdminUserAccountStatus;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.enums.UserRestrictionType;
import com.gameapi.user.model.dto.AdminUserAccountRowDTO;
import com.gameapi.user.model.dto.AdminUserListItemDTO;
import com.gameapi.user.model.dto.AdminUserRestrictionViewDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 后台用户列表与限制视图组装。 */
final class AdminUserViews {

    private AdminUserViews() {
        // 禁止实例化。
    }

    static AdminUserListItemDTO item(
            AdminUserAccountRowDTO row,
            Map<Long, String> nicknames,
            Map<Long, List<UserRestrictionRecordDTO>> restrictions,
            Map<Long, List<String>> providers) {
        long userId = row.getUserId();
        List<UserRestrictionRecordDTO> active = restrictions.get(userId);
        if (active == null) {
            active = List.of();
        }
        return AdminUserListItemDTO.builder()
                .userId(userId)
                .nickname(nicknames.get(userId))
                .registerMethod(registerMethod(row.getRegisterMethod()))
                .boundMethod(boundMethods(row.getPhone(), row.getEmail(), providers.get(userId)))
                .emailMasked(LoginMasker.email(row.getEmail()))
                .phoneMasked(LoginMasker.phone(row.getPhone()))
                .accountStatus(accountStatus(active))
                .restrictions(types(active))
                .createdAt(row.createdAtUtc())
                .build();
    }

    static List<AdminUserRestrictionViewDTO> restrictionViews(List<UserRestrictionRecordDTO> records) {
        List<AdminUserRestrictionViewDTO> views = new ArrayList<>(records.size());
        for (UserRestrictionRecordDTO record : records) {
            views.add(AdminUserRestrictionViewDTO.builder()
                    .restrictionType(record.getRestrictionType())
                    .reason(record.getReason())
                    .expireAt(record.expireAtUtc())
                    .remark(record.getRemark())
                    .build());
        }
        return List.copyOf(views);
    }

    static String accountStatus(List<UserRestrictionRecordDTO> records) {
        boolean login = false;
        boolean other = false;
        for (UserRestrictionRecordDTO record : records) {
            if (record.typeIs(UserRestrictionType.LOGIN.name())) {
                login = true;
            } else {
                other = true;
            }
        }
        if (login) {
            return AdminUserAccountStatus.LOGIN_RESTRICTED.name();
        }
        if (other) {
            return AdminUserAccountStatus.RESTRICTED.name();
        }
        return AdminUserAccountStatus.NORMAL.name();
    }

    static List<String> boundMethods(String phone, String email, List<String> oauthProviders) {
        List<String> methods = new ArrayList<>(ProfileLimits.BOUND_METHOD_CAPACITY);
        if (phone != null) {
            methods.add(RegisterMethod.PHONE.name());
        }
        if (email != null) {
            methods.add(RegisterMethod.EMAIL.name());
        }
        if (oauthProviders != null) {
            methods.addAll(oauthProviders);
        }
        return List.copyOf(methods);
    }

    static String formatUtc(LocalDateTime time) {
        return UtcTimes.format(time.toInstant(ZoneOffset.UTC));
    }

    private static String registerMethod(String raw) {
        if (raw == null || raw.isBlank()) {
            return RegisterMethod.INTERNAL.name();
        }
        return raw;
    }

    private static List<String> types(List<UserRestrictionRecordDTO> records) {
        List<String> types = new ArrayList<>(records.size());
        for (UserRestrictionRecordDTO record : records) {
            types.add(record.getRestrictionType());
        }
        return List.copyOf(types);
    }
}
