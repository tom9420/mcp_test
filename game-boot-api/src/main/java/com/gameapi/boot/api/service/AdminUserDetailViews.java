package com.gameapi.boot.api.service;

import com.gameapi.boot.api.model.vo.AdminUserDetailVO;
import com.gameapi.boot.api.model.vo.AdminUserKycVO;
import com.gameapi.boot.api.model.vo.AdminUserProfileVO;
import com.gameapi.boot.api.model.vo.AdminUserSecurityVO;
import com.gameapi.boot.api.model.vo.AdminUserWalletVO;
import com.gameapi.user.constant.ProfileLimits;
import com.gameapi.user.enums.BindPhoneStatus;
import com.gameapi.user.model.dto.UserProfileRecordDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.service.AdminUserQueryService;
import com.gameapi.user.service.LoginMasker;
import com.gameapi.wallet.model.dto.WalletSnapshot;
import com.gameapi.wallet.service.KycHardCheck;
import com.gameapi.wallet.service.WalletAmountFormat;
import java.util.List;
import java.util.Optional;

/** 组装后台用户详情视图。 */
final class AdminUserDetailViews {

    private AdminUserDetailViews() {
        // 禁止实例化。
    }

    static AdminUserDetailVO detail(
            AdminUserQueryService userQueryService,
            UserProfileRecordDTO record,
            List<UserRestrictionRecordDTO> restrictions,
            Optional<WalletSnapshot> snapshot,
            String freeze) {
        return AdminUserDetailVO.builder()
                .profile(profile(userQueryService, record, restrictions))
                .security(security(userQueryService, record))
                .wallet(wallet(snapshot))
                .kyc(AdminUserKycVO.builder()
                        .kycStatus(KycHardCheck.STATUS_NONE)
                        .build())
                .vipLevel(ProfileLimits.VIP_LEVEL_PLACEHOLDER)
                .restrictions(userQueryService.restrictionViews(record.getUserId()))
                .internalFreeze(freeze)
                .records(List.of())
                .notes(List.of())
                .build();
    }

    private static AdminUserProfileVO profile(
            AdminUserQueryService userQueryService,
            UserProfileRecordDTO record,
            List<UserRestrictionRecordDTO> restrictions) {
        return AdminUserProfileVO.builder()
                .userId(record.getUserId())
                .nickname(record.getNickname())
                .avatarUrl(record.getAvatarUrl())
                .registerMethod(record.getRegisterMethod())
                .createdAt(userQueryService.createdAtUtc(record.getUserId()))
                .accountStatus(userQueryService.accountStatus(restrictions))
                .build();
    }

    private static AdminUserSecurityVO security(AdminUserQueryService userQueryService, UserProfileRecordDTO record) {
        String phone = record.getPhone();
        String phoneStatus = phone == null ? BindPhoneStatus.UNBOUND.name() : BindPhoneStatus.BOUND.name();
        return AdminUserSecurityVO.builder()
                .boundMethod(userQueryService.boundMethods(record))
                .emailMasked(LoginMasker.email(record.getEmail()))
                .phoneMasked(LoginMasker.phone(phone))
                .phoneStatus(phoneStatus)
                .passwordSet(record.isPasswordSet())
                .lastPasswordUpdate(record.lastPasswordUpdateUtc())
                .build();
    }

    private static AdminUserWalletVO wallet(Optional<WalletSnapshot> snapshot) {
        if (snapshot.isEmpty()) {
            return null;
        }
        WalletSnapshot loaded = snapshot.get();
        return AdminUserWalletVO.builder()
                .gcBalance(WalletAmountFormat.gc(loaded.getGcAvailable()))
                .scBalance(WalletAmountFormat.sc(loaded.getScAvailable()))
                .build();
    }
}
