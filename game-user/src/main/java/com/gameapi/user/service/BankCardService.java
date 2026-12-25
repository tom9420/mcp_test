package com.gameapi.user.service;

import com.gameapi.user.enums.BankBindStatus;
import com.gameapi.user.enums.BankReviewStatus;
import com.gameapi.user.model.dto.BankCardBindCommandDTO;
import com.gameapi.user.model.dto.BankCardBindResultDTO;
import com.gameapi.user.model.dto.BankCardInsertDTO;
import com.gameapi.user.model.dto.BankCardRecordDTO;
import com.gameapi.user.model.dto.BankCardReplaceCommandDTO;
import com.gameapi.user.model.dto.BankCardReplaceInsertDTO;
import com.gameapi.user.model.dto.BankCardReplaceRecordDTO;
import com.gameapi.user.model.dto.BankCardReplaceResultDTO;
import com.gameapi.user.model.dto.BankCardViewDTO;
import com.gameapi.user.model.dto.MaskedBankDTO;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 用户侧查询绑卡、首次绑定与更换申请。 */
public final class BankCardService {

    private static final Logger LOG = LoggerFactory.getLogger(BankCardService.class);

    private final BankCardStore bankCardStore;

    private final BankCardCipher bankCardCipher;

    private final SnowflakeIdGenerator idGenerator;

    /**
     * 构造绑卡服务。
     *
     * @param bankCardStore 绑卡存储
     * @param bankCardCipher 字段加密器
     * @param idGenerator ID 生成器
     */
    public BankCardService(
            BankCardStore bankCardStore, BankCardCipher bankCardCipher, SnowflakeIdGenerator idGenerator) {
        this.bankCardStore = bankCardStore;
        this.bankCardCipher = bankCardCipher;
        this.idGenerator = idGenerator;
    }

    /**
     * 查询当前用户绑卡状态。只读，不解密完整账号。
     *
     * @param userId 当前用户
     * @return 绑卡视图
     */
    public BankCardViewDTO query(long userId) {
        Optional<BankCardRecordDTO> card = bankCardStore.findCardByUserId(userId);
        Optional<BankCardReplaceRecordDTO> pending = bankCardStore.findPendingReplace(userId);
        if (card.isEmpty()) {
            return emptyView();
        }
        BankCardRecordDTO record = card.get();
        boolean reviewing = pending.isPresent();
        return BankCardViewDTO.builder()
                .bankBindStatus(reviewing ? BankBindStatus.REVIEWING : BankBindStatus.BOUND)
                .reviewStatus(reviewing ? BankReviewStatus.REVIEWING : BankReviewStatus.NONE)
                .bankCardId(Long.toString(record.getBankCardId()))
                .maskedBank(toMasked(record))
                .reviewId(reviewing ? Long.toString(pending.get().getReplaceId()) : null)
                .build();
    }

    /**
     * 首次绑定。成功即 bound，不创建审核单。
     *
     * @param command 绑定命令
     * @return 绑定结果
     */
    public BankCardBindResultDTO bind(BankCardBindCommandDTO command) {
        String holder = BankCardValidator.requireHolder(command.getHolder());
        String bankName = BankCardValidator.requireBankName(command.getBankName());
        String routing = BankCardValidator.requireRouting(command.getRoutingNumber());
        String account = BankCardValidator.requireAccount(command.getAccountNumber());
        long bankCardId = idGenerator.nextId();
        bankCardStore.insertCard(BankCardInsertDTO.builder()
                .bankCardId(bankCardId)
                .userId(command.getUserId())
                .holderCipher(bankCardCipher.encrypt(holder))
                .holderMasked(BankCardMasker.holder(holder))
                .bankName(bankName)
                .routingCipher(bankCardCipher.encrypt(routing))
                .routingLast4(BankCardMasker.last4(routing))
                .accountCipher(bankCardCipher.encrypt(account))
                .accountLast4(BankCardMasker.last4(account))
                .build());
        if (LOG.isInfoEnabled()) {
            LOG.info("bank card bound userId={} bankCardId={}", command.getUserId(), bankCardId);
        }
        return BankCardBindResultDTO.builder()
                .bankCardId(Long.toString(bankCardId))
                .status(BankBindStatus.BOUND.name().toLowerCase(Locale.ROOT))
                .build();
    }

    /**
     * 提交更换申请。不解绑、不换卡。
     *
     * @param command 申请命令
     * @return 申请结果
     */
    public BankCardReplaceResultDTO replaceRequest(BankCardReplaceCommandDTO command) {
        long bankCardId = BankCardValidator.requireCardId(command.getBankCardId());
        String reason = BankCardValidator.requireReason(command.getReason());
        BankCardReplaceRecordDTO created = bankCardStore.insertReplace(BankCardReplaceInsertDTO.builder()
                .replaceId(idGenerator.nextId())
                .userId(command.getUserId())
                .bankCardId(bankCardId)
                .reason(reason)
                .build());
        if (LOG.isInfoEnabled()) {
            LOG.info(
                    "bank card replace requested userId={} bankCardId={} reviewId={}",
                    command.getUserId(),
                    bankCardId,
                    created.getReplaceId());
        }
        return BankCardReplaceResultDTO.builder()
                .reviewId(Long.toString(created.getReplaceId()))
                .status(BankBindStatus.REVIEWING.name().toLowerCase(Locale.ROOT))
                .build();
    }

    private static BankCardViewDTO emptyView() {
        return BankCardViewDTO.builder()
                .bankBindStatus(BankBindStatus.NONE)
                .reviewStatus(BankReviewStatus.NONE)
                .bankCardId(null)
                .maskedBank(null)
                .reviewId(null)
                .build();
    }

    private static MaskedBankDTO toMasked(BankCardRecordDTO record) {
        return MaskedBankDTO.builder()
                .holderMasked(record.getHolderMasked())
                .bankName(record.getBankName())
                .routingMasked(BankCardMasker.routingFromLast4(record.getRoutingLast4()))
                .accountMasked(BankCardMasker.accountFromLast4(record.getAccountLast4()))
                .build();
    }
}
