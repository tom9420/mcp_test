package com.gameapi.boot.api.service;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.service.AdminUserAuditService;
import com.gameapi.boot.api.model.request.AdminUserFreezeRequest;
import com.gameapi.boot.api.model.request.AdminUserStatusUpdateRequest;
import com.gameapi.boot.api.model.vo.AdminUserFreezeVO;
import com.gameapi.boot.api.model.vo.AdminUserStatusUpdatedVO;
import com.gameapi.user.enums.UserRestrictionStatus;
import com.gameapi.user.enums.UserRestrictionType;
import com.gameapi.user.model.dto.UserRestrictionCommandDTO;
import com.gameapi.user.model.dto.UserRestrictionSavedDTO;
import com.gameapi.user.service.AdminUserQueryService;
import com.gameapi.user.service.UserRestrictionService;
import com.gameapi.wallet.model.dto.WalletFreezePageDTO;
import com.gameapi.wallet.model.dto.WalletFreezePageQueryDTO;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 编排账号限制与内部冻结查询。限制先写用户库，再写配置库审计。 */
@Service
@RequiredArgsConstructor
public class AdminUserRestrictApiService {

    private final AdminUserAuditService auditService;
    private final AdminUserQueryService userQueryService;
    private final UserRestrictionService restrictionService;
    private final AdminUserWalletSupport walletSupport;

    /**
     * 施加或解除限制，并写审计。
     *
     * @param identity 当前身份
     * @param request 更新请求
     * @return 更新结果
     */
    public AdminUserStatusUpdatedVO updateStatus(AdminIdentityDTO identity, AdminUserStatusUpdateRequest request) {
        auditService.requireRestrict(identity);
        String reason = request.getReason();
        UserRestrictionSavedDTO saved = restrictionService.update(UserRestrictionCommandDTO.builder()
                .userId(request.getUserId())
                .restrictionType(UserRestrictionType.fromRaw(request.getRestrictionType()))
                .status(UserRestrictionStatus.fromRaw(request.getStatus()))
                .reason(reason)
                .durationSeconds(request.getDuration())
                .remark(request.getRemark())
                .operatorId(identity.getOperatorId())
                .build());
        String trimmedReason = reason.trim();
        long auditId = auditService.writeRestrictionAudit(
                identity, trimmedReason, saved.getBeforeValue(), saved.getAfterValue());
        return AdminUserStatusUpdatedVO.builder()
                .success(saved.isSuccess())
                .auditId(auditId)
                .build();
    }

    /**
     * 查询内部冻结明细。
     *
     * @param identity 当前身份
     * @param request 查询参数
     * @return 冻结结果
     */
    public AdminUserFreezeVO freeze(AdminIdentityDTO identity, AdminUserFreezeRequest request) {
        auditService.requireFreezeView(identity);
        long userId = AdminUserQueryNormalizer.requireUserId(request.getUserId(), null);
        userQueryService.requireUser(userId);
        LocalDateTime startAt = AdminUserQueryNormalizer.parseUtc(request.getStart());
        LocalDateTime endAt = AdminUserQueryNormalizer.parseUtc(request.getEnd());
        LocalDateTime[] window = walletSupport.window(startAt, endAt);
        int[] page = AdminUserQueryNormalizer.freezePage(request.getPage(), request.getPageSize());
        WalletFreezePageDTO result = walletSupport.freezePage(WalletFreezePageQueryDTO.builder()
                .userId(userId)
                .status(request.getStatus())
                .startAt(window[0])
                .endAt(window[1])
                .page(page[0])
                .pageSize(page[1])
                .build());
        return AdminUserFreezeVO.builder()
                .list(result.getList())
                .total(result.getTotal())
                .internalFreeze(result.getInternalFreeze())
                .build();
    }
}
