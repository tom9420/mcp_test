package com.gameapi.boot.api.support;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.enums.UserRestrictionStatus;
import com.gameapi.user.enums.UserRestrictionType;
import com.gameapi.user.model.dto.UserRestrictionCommandDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.model.dto.UserRestrictionSavedDTO;
import com.gameapi.user.service.UserRestrictionStore;
import java.net.HttpURLConnection;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** 测试用内存限制存储。 */
public final class InMemoryUserRestrictionStore implements UserRestrictionStore {

    private final InMemoryUserStore userStore;
    private final Map<String, UserRestrictionRecordDTO> rows = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong(1L);

    /**
     * 构造内存限制存储。
     *
     * @param userStore 用户存储
     */
    public InMemoryUserRestrictionStore(InMemoryUserStore userStore) {
        this.userStore = userStore;
    }

    /** 清空限制。 */
    public void reset() {
        rows.clear();
    }

    /**
     * 把指定限制的到期时间改到过去，便于覆盖到期失效。
     *
     * @param userId 用户 ID
     * @param restrictionType 限制类型
     */
    public void expire(long userId, UserRestrictionType restrictionType) {
        String key = key(userId, restrictionType.name());
        UserRestrictionRecordDTO current = rows.get(key);
        if (current == null) {
            return;
        }
        rows.put(
                key,
                UserRestrictionRecordDTO.builder()
                        .restrictionId(current.getRestrictionId())
                        .userId(current.getUserId())
                        .restrictionType(current.getRestrictionType())
                        .status(current.getStatus())
                        .reason(current.getReason())
                        .remark(current.getRemark())
                        .expireAt(utcNow().minusSeconds(1L))
                        .updatedAt(current.getUpdatedAt())
                        .build());
    }

    /**
     * 返回限制行数。
     *
     * @return 行数
     */
    public int size() {
        return rows.size();
    }

    @Override
    public synchronized UserRestrictionSavedDTO apply(UserRestrictionCommandDTO command) {
        if (userStore.findById(command.getUserId()).isEmpty()) {
            throw new ApiException(
                    ApiCodes.NOT_FOUND, ApiMessages.USER_NOT_FOUND.text(), HttpURLConnection.HTTP_NOT_FOUND);
        }
        String key = key(command.getUserId(), command.getRestrictionType().name());
        UserRestrictionRecordDTO current = rows.get(key);
        LocalDateTime now = utcNow();
        if (current == null) {
            current = seed(command, now);
            rows.put(key, current);
        }
        if (command.getStatus() == UserRestrictionStatus.LIFTED) {
            return lift(key, current, command, now);
        }
        return activate(key, current, command, now);
    }

    @Override
    public List<UserRestrictionRecordDTO> listActive(long userId) {
        LocalDateTime now = utcNow();
        List<UserRestrictionRecordDTO> active = new ArrayList<>();
        for (UserRestrictionRecordDTO row : rows.values()) {
            if (row.getUserId() == userId && effective(row, now)) {
                active.add(row);
            }
        }
        return List.copyOf(active);
    }

    @Override
    public boolean hasActive(long userId, UserRestrictionType restrictionType) {
        UserRestrictionRecordDTO row = rows.get(key(userId, restrictionType.name()));
        return row != null && effective(row, utcNow());
    }

    private UserRestrictionSavedDTO activate(
            String key, UserRestrictionRecordDTO current, UserRestrictionCommandDTO command, LocalDateTime now) {
        String before = summary(current);
        if (effective(current, now)
                && command.getReason().equals(current.getReason())
                && Duration.between(current.getUpdatedAt(), current.getExpireAt())
                                .getSeconds()
                        == command.getDurationSeconds()) {
            return unchanged(before);
        }
        UserRestrictionRecordDTO next = UserRestrictionRecordDTO.builder()
                .restrictionId(current.getRestrictionId())
                .userId(current.getUserId())
                .restrictionType(current.getRestrictionType())
                .status(UserRestrictionStatus.ACTIVE.code())
                .reason(command.getReason())
                .remark(command.getRemark())
                .expireAt(now.plusSeconds(command.getDurationSeconds()))
                .updatedAt(now)
                .build();
        rows.put(key, next);
        return changed(before, summary(next));
    }

    private UserRestrictionSavedDTO lift(
            String key, UserRestrictionRecordDTO current, UserRestrictionCommandDTO command, LocalDateTime now) {
        String before = summary(current);
        if (!effective(current, now)) {
            return unchanged(before);
        }
        UserRestrictionRecordDTO next = UserRestrictionRecordDTO.builder()
                .restrictionId(current.getRestrictionId())
                .userId(current.getUserId())
                .restrictionType(current.getRestrictionType())
                .status(UserRestrictionStatus.LIFTED.code())
                .reason(command.getReason())
                .remark(null)
                .expireAt(current.getExpireAt())
                .updatedAt(now)
                .build();
        rows.put(key, next);
        return changed(before, summary(next));
    }

    private UserRestrictionRecordDTO seed(UserRestrictionCommandDTO command, LocalDateTime now) {
        return UserRestrictionRecordDTO.builder()
                .restrictionId(ids.getAndIncrement())
                .userId(command.getUserId())
                .restrictionType(command.getRestrictionType().name())
                .status(UserRestrictionStatus.LIFTED.code())
                .reason(command.getReason())
                .remark(command.getRemark())
                .expireAt(now)
                .updatedAt(now)
                .build();
    }

    private static boolean effective(UserRestrictionRecordDTO row, LocalDateTime now) {
        return row.getStatus() == UserRestrictionStatus.ACTIVE.code()
                && row.getExpireAt().isAfter(now);
    }

    private static String summary(UserRestrictionRecordDTO row) {
        return row.getRestrictionType() + ":" + row.getStatus() + ":" + row.getReason();
    }

    private static UserRestrictionSavedDTO unchanged(String value) {
        return UserRestrictionSavedDTO.builder()
                .success(true)
                .changed(false)
                .beforeValue(value)
                .afterValue(value)
                .build();
    }

    private static UserRestrictionSavedDTO changed(String before, String after) {
        return UserRestrictionSavedDTO.builder()
                .success(true)
                .changed(true)
                .beforeValue(before)
                .afterValue(after)
                .build();
    }

    private static String key(long userId, String type) {
        return userId + ":" + type;
    }

    private static LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
    }
}
