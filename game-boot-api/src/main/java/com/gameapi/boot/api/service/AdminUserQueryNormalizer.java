package com.gameapi.boot.api.service;

import com.gameapi.boot.api.model.request.AdminUserListRequest;
import com.gameapi.user.constant.AdminUserLimits;
import com.gameapi.user.model.dto.AdminUserListQueryDTO;
import com.gameapi.wallet.constant.WalletFreezeLimits;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** 规范化后台用户查询入参。 */
public final class AdminUserQueryNormalizer {

    private AdminUserQueryNormalizer() {
        // 禁止实例化。
    }

    /**
     * 解析列表条件。无业务条件时拒绝。
     *
     * @param request 查询参数
     * @return 查询条件
     */
    public static AdminUserListQueryDTO listQuery(AdminUserListRequest request) {
        Long resolvedId = request.getUserId() != null ? request.getUserId() : request.getUid();
        String normalizedEmail = AdminUserPages.blankToNull(request.getEmail());
        if (normalizedEmail != null) {
            normalizedEmail = normalizedEmail.toLowerCase(Locale.ROOT);
        }
        String normalizedPhone = AdminUserPages.blankToNull(request.getPhone());
        String normalizedCountry = AdminUserPages.blankToNull(request.getCountryCode());
        if (normalizedPhone != null && normalizedCountry == null) {
            throw AdminUserPages.bad("countryCode is required");
        }
        Integer statusCode = AdminUserFilterParser.parseStatus(request.getStatus());
        String method = AdminUserFilterParser.parseRegisterMethod(request.getRegisterMethod());
        String bound = AdminUserFilterParser.parseBoundMethod(request.getBoundMethod());
        requireAny(resolvedId, normalizedEmail, normalizedPhone, statusCode != null || method != null || bound != null);
        int resolvedPage =
                AdminUserPages.page(request.getPage(), AdminUserLimits.DEFAULT_PAGE, AdminUserLimits.MAX_PAGE);
        int resolvedSize = AdminUserPages.page(
                request.getPageSize(), AdminUserLimits.DEFAULT_PAGE_SIZE, AdminUserLimits.MAX_PAGE_SIZE);
        return AdminUserListQueryDTO.builder()
                .userId(resolvedId)
                .email(normalizedEmail)
                .countryCode(normalizedCountry)
                .phone(normalizedPhone)
                .status(statusCode)
                .registerMethod(method)
                .boundMethod(bound)
                .page(resolvedPage)
                .pageSize(resolvedSize)
                .offset((resolvedPage - 1) * resolvedSize)
                .build();
    }

    /**
     * 解析详情用户 ID。
     *
     * @param userId 用户 ID
     * @param uid 原文 uid
     * @return 用户 ID
     */
    public static long requireUserId(Long userId, Long uid) {
        Long resolved = userId != null ? userId : uid;
        if (resolved == null || resolved <= 0L) {
            throw AdminUserPages.bad("userId is required");
        }
        return resolved;
    }

    /**
     * 解析冻结查询页码。
     *
     * @param page 页码
     * @param pageSize 每页条数
     * @return 页码与大小
     */
    public static int[] freezePage(Integer page, Integer pageSize) {
        return new int[] {
            AdminUserPages.page(page, WalletFreezeLimits.DEFAULT_PAGE, WalletFreezeLimits.MAX_PAGE),
            AdminUserPages.page(pageSize, WalletFreezeLimits.DEFAULT_PAGE_SIZE, WalletFreezeLimits.MAX_PAGE_SIZE)
        };
    }

    /**
     * 解析 UTC 时间。
     *
     * @param raw 原始时间
     * @return UTC 本地时间，空值返回 null
     */
    public static LocalDateTime parseUtc(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.ofInstant(Instant.parse(raw.trim()), ZoneOffset.UTC);
        } catch (DateTimeParseException ex) {
            throw AdminUserPages.bad("time is invalid", ex);
        }
    }

    /**
     * 判断渠道过滤是否应返回空列表。
     *
     * @param channel 渠道
     * @return 传入非空渠道时返回 true
     */
    public static boolean emptyChannel(String channel) {
        return channel != null && !channel.isBlank();
    }

    private static void requireAny(Long userId, String email, String phone, boolean other) {
        if (userId == null && email == null && phone == null && !other) {
            throw AdminUserPages.bad("at least one query condition is required");
        }
    }
}
