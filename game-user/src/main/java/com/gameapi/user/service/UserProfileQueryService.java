package com.gameapi.user.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.constant.ProfileLimits;
import com.gameapi.user.enums.BindPhoneStatus;
import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.model.dto.UserProfileRecordDTO;
import com.gameapi.user.model.dto.UserProfileViewDTO;
import com.gameapi.user.model.dto.UserSecurityStatusDTO;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.List;

/** 组装个人中心资料与安全状态。联系方式在本层脱敏。 */
public final class UserProfileQueryService {

    private final UserProfileQueryStore profileQueryStore;
    private final LoginStore loginStore;

    /**
     * 构造资料查询服务。
     *
     * @param profileQueryStore 资料存储
     * @param loginStore 第三方绑定存储
     */
    public UserProfileQueryService(UserProfileQueryStore profileQueryStore, LoginStore loginStore) {
        this.profileQueryStore = profileQueryStore;
        this.loginStore = loginStore;
    }

    /**
     * 读取当前用户的资料与安全摘要。
     *
     * @param userId 当前用户 ID
     * @return 资料视图
     */
    public UserProfileViewDTO profileView(long userId) {
        UserProfileRecordDTO record = requireRecord(userId);
        List<String> boundMethod = boundMethods(record);
        return UserProfileViewDTO.builder()
                .userId(record.getUserId())
                .nickname(record.getNickname())
                .avatarUrl(record.getAvatarUrl())
                .registerMethod(registerMethod(record.getRegisterMethod()))
                .boundMethod(boundMethod)
                .emailMasked(LoginMasker.email(record.getEmail()))
                .phoneMasked(LoginMasker.phone(record.getPhone()))
                .phoneStatus(phoneStatus(record.getPhone()))
                .passwordSet(record.isPasswordSet())
                .accountStatus(accountStatus(record.getStatus()))
                .build();
    }

    /**
     * 读取当前用户的安全状态。
     *
     * @param userId 当前用户 ID
     * @return 安全状态
     */
    public UserSecurityStatusDTO securityStatus(long userId) {
        UserProfileRecordDTO record = requireRecord(userId);
        return UserSecurityStatusDTO.builder()
                .userId(record.getUserId())
                .registerMethod(registerMethod(record.getRegisterMethod()))
                .boundMethod(boundMethods(record))
                .emailMasked(LoginMasker.email(record.getEmail()))
                .phoneMasked(LoginMasker.phone(record.getPhone()))
                .passwordSet(record.isPasswordSet())
                .lastPasswordUpdate(record.lastPasswordUpdateUtc())
                .build();
    }

    private UserProfileRecordDTO requireRecord(long userId) {
        return profileQueryStore.findByUserId(userId).orElseThrow(UserProfileQueryService::userMissing);
    }

    private List<String> boundMethods(UserProfileRecordDTO record) {
        List<String> methods = new ArrayList<>(ProfileLimits.BOUND_METHOD_CAPACITY);
        if (record.getPhone() != null) {
            methods.add(RegisterMethod.PHONE.name());
        }
        if (record.getEmail() != null) {
            methods.add(RegisterMethod.EMAIL.name());
        }
        for (OauthProvider provider : loginStore.listProviders(record.getUserId())) {
            methods.add(provider.name());
        }
        return List.copyOf(methods);
    }

    private static String phoneStatus(String phone) {
        if (phone == null) {
            return BindPhoneStatus.UNBOUND.name();
        }
        return BindPhoneStatus.BOUND.name();
    }

    private static String registerMethod(String raw) {
        if (raw == null || raw.isBlank()) {
            return RegisterMethod.INTERNAL.name();
        }
        return raw;
    }

    private static String accountStatus(int status) {
        for (AccountStatus value : AccountStatus.values()) {
            if (value.code() == status) {
                return value.name();
            }
        }
        return Integer.toString(status);
    }

    private static ApiException userMissing() {
        return new ApiException(
                ApiCodes.NOT_FOUND, ApiMessages.USER_NOT_FOUND.text(), HttpURLConnection.HTTP_NOT_FOUND);
    }
}
