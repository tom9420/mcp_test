package com.gameapi.boot.api.support;

import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.model.dto.AdminUserAccountRowDTO;
import com.gameapi.user.model.dto.AdminUserListQueryDTO;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.service.LoginStore;
import com.gameapi.user.service.UserAdminQueryStore;
import com.gameapi.user.service.UserRestrictionStore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 测试用内存后台用户查询。 */
public final class InMemoryAdminUserQueryStore implements UserAdminQueryStore {

    private final InMemoryUserStore userStore;
    private final LoginStore loginStore;
    private final UserRestrictionStore restrictionStore;

    /**
     * 构造内存查询存储。
     *
     * @param userStore 用户存储
     * @param loginStore 登录存储
     * @param restrictionStore 限制存储
     */
    public InMemoryAdminUserQueryStore(
            InMemoryUserStore userStore, LoginStore loginStore, UserRestrictionStore restrictionStore) {
        this.userStore = userStore;
        this.loginStore = loginStore;
        this.restrictionStore = restrictionStore;
    }

    @Override
    public List<AdminUserAccountRowDTO> listAccounts(AdminUserListQueryDTO query) {
        List<AdminUserAccountRowDTO> matched = matched(query);
        int from = Math.min(query.getOffset(), matched.size());
        int to = Math.min(from + query.getPageSize(), matched.size());
        return List.copyOf(matched.subList(from, to));
    }

    @Override
    public long countAccounts(AdminUserListQueryDTO query) {
        return matched(query).size();
    }

    @Override
    public boolean exists(long userId) {
        return userStore.findById(userId).isPresent();
    }

    @Override
    public Optional<LocalDateTime> createdAt(long userId) {
        return Optional.ofNullable(userStore.createdAt(userId));
    }

    @Override
    public Map<Long, String> nicknames(List<Long> userIds) {
        return Map.of();
    }

    @Override
    public List<UserRestrictionRecordDTO> listActiveByUserIds(List<Long> userIds) {
        List<UserRestrictionRecordDTO> records = new ArrayList<>();
        for (Long userId : userIds) {
            records.addAll(restrictionStore.listActive(userId));
        }
        return List.copyOf(records);
    }

    @Override
    public Map<Long, List<String>> oauthProviders(List<Long> userIds) {
        Map<Long, List<String>> grouped = new HashMap<>();
        for (Long userId : userIds) {
            List<String> names = new ArrayList<>();
            for (OauthProvider provider : loginStore.listProviders(userId)) {
                names.add(provider.name());
            }
            grouped.put(userId, names);
        }
        return grouped;
    }

    private List<AdminUserAccountRowDTO> matched(AdminUserListQueryDTO query) {
        List<AdminUserAccountRowDTO> rows = new ArrayList<>();
        for (Map.Entry<Long, LoginAccountDTO> entry : userStore.identities().entrySet()) {
            AdminUserAccountRowDTO row = toRow(entry.getKey(), entry.getValue());
            if (matches(row, query)) {
                rows.add(row);
            }
        }
        rows.sort(Comparator.comparing(AdminUserAccountRowDTO::getCreatedAt)
                .reversed()
                .thenComparing(AdminUserAccountRowDTO::getUserId, Comparator.reverseOrder()));
        return rows;
    }

    private AdminUserAccountRowDTO toRow(long userId, LoginAccountDTO identity) {
        return AdminUserAccountRowDTO.builder()
                .userId(userId)
                .registerMethod(userStore.registerMethod(userId))
                .phone(identity.getPhone())
                .email(identity.getEmail())
                .status(identity.getStatus())
                .createdAt(userStore.createdAt(userId))
                .build();
    }

    private boolean matches(AdminUserAccountRowDTO row, AdminUserListQueryDTO query) {
        if (query.getUserId() != null && row.getUserId() != query.getUserId()) {
            return false;
        }
        if (query.getEmail() != null && !query.getEmail().equals(row.getEmail())) {
            return false;
        }
        if (query.getPhone() != null && !query.getPhone().equals(row.getPhone())) {
            return false;
        }
        if (query.getStatus() != null && row.getStatus() != query.getStatus()) {
            return false;
        }
        if (query.getRegisterMethod() != null && !query.getRegisterMethod().equals(row.getRegisterMethod())) {
            return false;
        }
        return boundMatches(row, query.getBoundMethod());
    }

    private boolean boundMatches(AdminUserAccountRowDTO row, String boundMethod) {
        if (boundMethod == null) {
            return true;
        }
        if (RegisterMethod.PHONE.name().equals(boundMethod)) {
            return row.getPhone() != null;
        }
        if (RegisterMethod.EMAIL.name().equals(boundMethod)) {
            return row.getEmail() != null;
        }
        for (OauthProvider provider : loginStore.listProviders(row.getUserId())) {
            if (provider.name().equals(boundMethod)) {
                return true;
            }
        }
        return false;
    }
}
