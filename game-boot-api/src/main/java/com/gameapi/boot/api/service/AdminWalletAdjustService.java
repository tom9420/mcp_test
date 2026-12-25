package com.gameapi.boot.api.service;

import com.gameapi.admin.enums.AdminPermissionCode;
import com.gameapi.admin.enums.WalletAdjustAction;
import com.gameapi.admin.enums.WalletAdjustStatus;
import com.gameapi.admin.model.dto.AdminAuditRecord;
import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.WalletAdjustInsert;
import com.gameapi.admin.model.dto.WalletAdjustRecord;
import com.gameapi.admin.service.AdminAuditStore;
import com.gameapi.admin.service.AdminAuthService;
import com.gameapi.admin.service.WalletAdjustStore;
import com.gameapi.boot.api.model.dto.AdminWalletAdjustCommand;
import com.gameapi.boot.api.model.dto.AdminWalletAdjustResult;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.service.SnowflakeIdGenerator;
import com.gameapi.wallet.model.dto.WalletAdminFundsCommand;
import com.gameapi.wallet.model.dto.WalletCreditDTO;
import com.gameapi.wallet.model.dto.WalletHoldDTO;
import com.gameapi.wallet.service.WalletAmountParser;
import com.gameapi.wallet.service.WalletFundsService;
import java.net.HttpURLConnection;
import java.util.Objects;
import java.util.Optional;

/** 编排人工调账单与资金服务，禁止直接改余额。 */
public final class AdminWalletAdjustService {

    private static final String FUNDS_IDEM_PREFIX = "ADJUST:";

    private static final String STATUS_SUCCESS = "SUCCESS";

    private final WalletAdjustStore adjustStore;
    private final WalletFundsService walletFundsService;
    private final AdminAuditStore auditStore;
    private final AdminAuthService authService;
    private final SnowflakeIdGenerator idGenerator;

    /**
     * 构造调账编排服务。
     *
     * @param adjustStore 调账存储
     * @param walletFundsService 资金服务
     * @param auditStore 审计存储
     * @param authService 认证服务
     * @param idGenerator ID 生成器
     */
    public AdminWalletAdjustService(
            WalletAdjustStore adjustStore,
            WalletFundsService walletFundsService,
            AdminAuditStore auditStore,
            AdminAuthService authService,
            SnowflakeIdGenerator idGenerator) {
        this.adjustStore = adjustStore;
        this.walletFundsService = walletFundsService;
        this.auditStore = auditStore;
        this.authService = authService;
        this.idGenerator = idGenerator;
    }

    /**
     * 提交人工调账。有权限即改余额。
     *
     * @param identity 当前后台身份
     * @param command 调账命令
     * @return 调账结果
     */
    public AdminWalletAdjustResult adjust(AdminIdentityDTO identity, AdminWalletAdjustCommand command) {
        authService.requirePermission(identity, AdminPermissionCode.WALLET_ADJUST);
        WalletAdjustAction action = AdminWalletAdjustValidator.requireAction(command);
        AdminWalletAdjustValidator.requireReasonAndKey(command);
        AdminWalletAdjustValidator.requireHoldRules(action, command);
        long amountMinor = WalletAmountParser.toMinorUnits(command.walletCurrency(), command.getAmount());
        WalletAdjustRecord ticket = findOrCreate(identity, command, action, amountMinor);
        assertSameTicket(ticket, command, action, amountMinor);
        if (ticket.getStatus() == WalletAdjustStatus.SUCCESS.code()) {
            return AdminWalletAdjustResult.builder()
                    .adjustId(ticket.getAdjustId())
                    .status(STATUS_SUCCESS)
                    .holdId(ticket.getHoldId())
                    .build();
        }
        return executeFunds(identity, command, action, ticket);
    }

    private AdminWalletAdjustResult executeFunds(
            AdminIdentityDTO identity,
            AdminWalletAdjustCommand command,
            WalletAdjustAction action,
            WalletAdjustRecord ticket) {
        try {
            FundsOutcome outcome = applyFunds(command, action, ticket);
            adjustStore.markSuccess(ticket.getAdjustId(), outcome.holdId, outcome.ledgerId);
            writeAudit(identity, command, ticket, outcome);
            return AdminWalletAdjustResult.builder()
                    .adjustId(ticket.getAdjustId())
                    .status(STATUS_SUCCESS)
                    .holdId(outcome.holdId)
                    .build();
        } catch (ApiException ex) {
            adjustStore.markFailed(ticket.getAdjustId());
            throw ex;
        }
    }

    private FundsOutcome applyFunds(
            AdminWalletAdjustCommand command, WalletAdjustAction action, WalletAdjustRecord ticket) {
        WalletAdminFundsCommand funds = WalletAdminFundsCommand.builder()
                .userId(command.getUserId())
                .currency(command.walletCurrency())
                .amount(command.getAmount())
                .adjustId(Long.toString(ticket.getAdjustId()))
                .idempotencyKey(ticket.getFundsIdemKey())
                .reason(command.getReason().trim())
                .holdId(command.getHoldId())
                .build();
        if (action == WalletAdjustAction.CREDIT) {
            WalletCreditDTO credited = walletFundsService.manualCredit(funds);
            return new FundsOutcome(null, credited.getLedgerId());
        }
        if (action == WalletAdjustAction.DEBIT) {
            WalletCreditDTO debited = walletFundsService.manualDebit(funds);
            return new FundsOutcome(null, debited.getLedgerId());
        }
        if (action == WalletAdjustAction.HOLD) {
            WalletHoldDTO held = walletFundsService.adminHold(funds);
            return new FundsOutcome(held.getHoldId(), null);
        }
        walletFundsService.adminRelease(funds);
        return new FundsOutcome(command.getHoldId(), null);
    }

    private WalletAdjustRecord findOrCreate(
            AdminIdentityDTO identity, AdminWalletAdjustCommand command, WalletAdjustAction action, long amountMinor) {
        Optional<WalletAdjustRecord> existing = adjustStore.findByIdemKey(command.getIdempotencyKey());
        if (existing.isPresent()) {
            return existing.get();
        }
        long adjustId = idGenerator.nextId();
        boolean inserted = adjustStore.insertProcessing(WalletAdjustInsert.builder()
                .adjustId(adjustId)
                .userId(command.getUserId())
                .currency(command.currencyName())
                .action(action.name())
                .amount(amountMinor)
                .reason(command.getReason().trim())
                .operatorId(identity.getOperatorId())
                .holdId(command.getHoldId())
                .idemKey(command.getIdempotencyKey())
                .fundsIdemKey(FUNDS_IDEM_PREFIX + adjustId)
                .build());
        if (inserted) {
            return adjustStore.findByIdemKey(command.getIdempotencyKey()).orElseThrow(this::conflict);
        }
        return adjustStore.findByIdemKey(command.getIdempotencyKey()).orElseThrow(this::conflict);
    }

    private void assertSameTicket(
            WalletAdjustRecord ticket, AdminWalletAdjustCommand command, WalletAdjustAction action, long amountMinor) {
        boolean sameHold =
                action != WalletAdjustAction.RELEASE || Objects.equals(ticket.getHoldId(), command.getHoldId());
        boolean same = ticket.getUserId() == command.getUserId()
                && command.currencyName().equals(ticket.getCurrency())
                && action.name().equals(ticket.getAction())
                && ticket.getAmount() == amountMinor
                && sameHold;
        if (!same) {
            throw conflict();
        }
    }

    private void writeAudit(
            AdminIdentityDTO identity,
            AdminWalletAdjustCommand command,
            WalletAdjustRecord ticket,
            FundsOutcome outcome) {
        auditStore.insertAudit(AdminAuditRecord.builder()
                .operatorId(identity.getOperatorId())
                .action(AdminPermissionCode.WALLET_ADJUST.code())
                .reason(command.getReason().trim())
                .beforeValue("adjustId=" + ticket.getAdjustId() + ",status=PROCESSING")
                .afterValue("adjustId=" + ticket.getAdjustId() + ",holdId=" + outcome.holdId)
                .build());
    }

    private ApiException conflict() {
        return new ApiException(
                ApiCodes.IDEMPOTENCY_CONFLICT,
                ApiMessages.IDEMPOTENCY_CONFLICT.text(),
                HttpURLConnection.HTTP_CONFLICT);
    }

    private static final class FundsOutcome {
        private final Long holdId;
        private final Long ledgerId;

        private FundsOutcome(Long holdId, Long ledgerId) {
            this.holdId = holdId;
            this.ledgerId = ledgerId;
        }
    }
}
