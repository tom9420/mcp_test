package com.gameapi.boot.api.service;

import com.gameapi.boot.api.model.vo.UserProfileSummaryVO;
import com.gameapi.boot.api.model.vo.UserSecurityStatusVO;
import com.gameapi.user.constant.ProfileLimits;
import com.gameapi.user.model.dto.UserProfileViewDTO;
import com.gameapi.user.model.dto.UserSecurityStatusDTO;
import com.gameapi.user.service.UserProfileQueryService;
import com.gameapi.wallet.model.dto.WalletAvailableBalanceDTO;
import com.gameapi.wallet.service.KycHardCheck;
import com.gameapi.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;

/** 编排个人中心概要与安全状态。用户库与钱包库分开读取。 */
@RequiredArgsConstructor
public class UserProfileApiService {

    private final UserProfileQueryService profileQueryService;
    private final WalletService walletService;
    private final KycHardCheck kycHardCheck;

    /**
     * 读取当前用户个人中心概要。钱包失败时整单失败，不清零。
     *
     * @param userId 当前用户 ID
     * @return 概要
     */
    public UserProfileSummaryVO summary(long userId) {
        UserProfileViewDTO profile = profileQueryService.profileView(userId);
        WalletAvailableBalanceDTO balances = walletService.availableBalances(userId);
        return UserProfileSummaryVO.builder()
                .userId(profile.getUserId())
                .nickname(profile.getNickname())
                .avatarUrl(profile.getAvatarUrl())
                .registerMethod(profile.getRegisterMethod())
                .boundMethod(profile.getBoundMethod())
                .emailMasked(profile.getEmailMasked())
                .phoneMasked(profile.getPhoneMasked())
                .phoneStatus(profile.getPhoneStatus())
                .kycStatus(kycHardCheck.statusForDisplay())
                .passwordSet(profile.isPasswordSet())
                .vipLevel(ProfileLimits.VIP_LEVEL_PLACEHOLDER)
                .gcBalance(balances.getGcBalance())
                .scBalance(balances.getScBalance())
                .accountStatus(profile.getAccountStatus())
                .build();
    }

    /**
     * 读取当前用户安全状态。不读钱包。
     *
     * @param userId 当前用户 ID
     * @return 安全状态
     */
    public UserSecurityStatusVO securityStatus(long userId) {
        UserSecurityStatusDTO status = profileQueryService.securityStatus(userId);
        return UserSecurityStatusVO.builder()
                .registerMethod(status.getRegisterMethod())
                .boundMethod(status.getBoundMethod())
                .emailMasked(status.getEmailMasked())
                .phoneMasked(status.getPhoneMasked())
                .passwordSet(status.isPasswordSet())
                .lastPasswordUpdate(status.getLastPasswordUpdate())
                .build();
    }
}
