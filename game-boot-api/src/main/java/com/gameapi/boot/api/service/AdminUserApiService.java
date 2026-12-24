package com.gameapi.boot.api.service;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.service.AdminUserAuditService;
import com.gameapi.boot.api.model.request.AdminUserListRequest;
import com.gameapi.boot.api.model.vo.AdminUserDetailVO;
import com.gameapi.boot.api.model.vo.AdminUserListVO;
import com.gameapi.user.model.dto.AdminUserListPageDTO;
import com.gameapi.user.model.dto.AdminUserListQueryDTO;
import com.gameapi.user.model.dto.UserProfileRecordDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.service.AdminUserQueryService;
import com.gameapi.wallet.model.dto.WalletSnapshot;
import com.gameapi.wallet.service.WalletAmountFormat;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 编排后台用户列表与详情。用户库与钱包库分开读取。 */
@Service
@RequiredArgsConstructor
public class AdminUserApiService {

    private final AdminUserAuditService auditService;
    private final AdminUserQueryService userQueryService;
    private final AdminUserWalletSupport walletSupport;

    /**
     * 分页列出用户。
     *
     * @param identity 当前身份
     * @param request 查询参数
     * @return 列表
     */
    public AdminUserListVO list(AdminIdentityDTO identity, AdminUserListRequest request) {
        auditService.requireView(identity);
        if (AdminUserQueryNormalizer.emptyChannel(request.getChannel())) {
            return AdminUserListVO.builder().list(List.of()).total(0L).build();
        }
        AdminUserListQueryDTO query = AdminUserQueryNormalizer.listQuery(request);
        AdminUserListPageDTO page = userQueryService.list(query);
        return AdminUserListVO.builder()
                .list(page.getList())
                .total(page.getTotal())
                .build();
    }

    /**
     * 读取用户详情。无冻结权限时不返回内部冻结金额。
     *
     * @param identity 当前身份
     * @param userId 用户 ID
     * @return 详情
     */
    public AdminUserDetailVO detail(AdminIdentityDTO identity, long userId) {
        auditService.requireView(identity);
        UserProfileRecordDTO record = userQueryService.requireProfile(userId);
        List<UserRestrictionRecordDTO> restrictions = userQueryService.activeRestrictions(userId);
        Optional<WalletSnapshot> snapshot = walletSupport.findSnapshot(userId);
        String freeze = freezeAmount(identity, snapshot);
        return AdminUserDetailViews.detail(userQueryService, record, restrictions, snapshot, freeze);
    }

    private String freezeAmount(AdminIdentityDTO identity, Optional<WalletSnapshot> snapshot) {
        if (!auditService.canViewFreeze(identity) || snapshot.isEmpty()) {
            return null;
        }
        WalletSnapshot loaded = snapshot.get();
        return WalletAmountFormat.sc(loaded.getLockedSc());
    }
}
