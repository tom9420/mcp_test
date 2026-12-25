package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.model.dto.AdminUserAccountRowDTO;
import com.gameapi.user.model.dto.AdminUserListItemDTO;
import com.gameapi.user.model.dto.AdminUserListPageDTO;
import com.gameapi.user.model.dto.AdminUserListQueryDTO;
import com.gameapi.user.model.dto.AdminUserRestrictionViewDTO;
import com.gameapi.user.model.dto.UserProfileRecordDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 组装后台用户列表与详情资料。联系方式在本层脱敏。 */
public final class AdminUserQueryService {

    private final UserAdminQueryStore queryStore;
    private final UserProfileQueryStore profileQueryStore;
    private final UserRestrictionStore restrictionStore;
    private final LoginStore loginStore;

    /**
     * 构造后台用户查询服务。
     *
     * @param queryStore 列表存储
     * @param profileQueryStore 资料存储
     * @param restrictionStore 限制存储
     * @param loginStore 第三方绑定存储
     */
    public AdminUserQueryService(
            UserAdminQueryStore queryStore,
            UserProfileQueryStore profileQueryStore,
            UserRestrictionStore restrictionStore,
            LoginStore loginStore) {
        this.queryStore = queryStore;
        this.profileQueryStore = profileQueryStore;
        this.restrictionStore = restrictionStore;
        this.loginStore = loginStore;
    }

    /**
     * 按条件分页列出用户。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    public AdminUserListPageDTO list(AdminUserListQueryDTO query) {
        List<AdminUserAccountRowDTO> rows = queryStore.listAccounts(query);
        long total = queryStore.countAccounts(query);
        List<Long> userIds = AdminUserGroups.userIds(rows);
        Map<Long, String> nicknames = queryStore.nicknames(userIds);
        Map<Long, List<UserRestrictionRecordDTO>> restrictions =
                AdminUserGroups.restrictions(queryStore.listActiveByUserIds(userIds));
        Map<Long, List<String>> providers = queryStore.oauthProviders(userIds);
        List<AdminUserListItemDTO> items = new ArrayList<>(rows.size());
        for (AdminUserAccountRowDTO row : rows) {
            items.add(AdminUserViews.item(row, nicknames, restrictions, providers));
        }
        return AdminUserListPageDTO.builder()
                .list(List.copyOf(items))
                .total(total)
                .build();
    }

    /**
     * 读取目标用户资料。不存在时 404。
     *
     * @param userId 用户 ID
     * @return 资料记录
     */
    public UserProfileRecordDTO requireProfile(long userId) {
        return profileQueryStore.findByUserId(userId).orElseThrow(AdminUserQueryService::userMissing);
    }

    /**
     * 读取注册时间。
     *
     * @param userId 用户 ID
     * @return UTC+0 时间
     */
    public String createdAtUtc(long userId) {
        return queryStore.createdAt(userId).map(AdminUserViews::formatUtc).orElse(null);
    }

    /**
     * 读取当前有效限制视图。
     *
     * @param userId 用户 ID
     * @return 有效限制
     */
    public List<AdminUserRestrictionViewDTO> restrictionViews(long userId) {
        return AdminUserViews.restrictionViews(restrictionStore.listActive(userId));
    }

    /**
     * 计算汇总账户状态。
     *
     * @param records 有效限制
     * @return 状态名
     */
    public String accountStatus(List<UserRestrictionRecordDTO> records) {
        return AdminUserViews.accountStatus(records);
    }

    /**
     * 读取有效限制。
     *
     * @param userId 用户 ID
     * @return 有效限制
     */
    public List<UserRestrictionRecordDTO> activeRestrictions(long userId) {
        return restrictionStore.listActive(userId);
    }

    /**
     * 组装绑定方式。
     *
     * @param record 资料
     * @return 绑定方式
     */
    public List<String> boundMethods(UserProfileRecordDTO record) {
        List<String> providers = new ArrayList<>();
        for (OauthProvider provider : loginStore.listProviders(record.getUserId())) {
            providers.add(provider.name());
        }
        return AdminUserViews.boundMethods(record.getPhone(), record.getEmail(), providers);
    }

    /**
     * 判断用户是否存在。
     *
     * @param userId 用户 ID
     */
    public void requireUser(long userId) {
        if (!queryStore.exists(userId)) {
            throw userMissing();
        }
    }

    private static ApiException userMissing() {
        return new ApiException(
                ApiCodes.NOT_FOUND, ApiMessages.USER_NOT_FOUND.text(), HttpURLConnection.HTTP_NOT_FOUND);
    }
}
