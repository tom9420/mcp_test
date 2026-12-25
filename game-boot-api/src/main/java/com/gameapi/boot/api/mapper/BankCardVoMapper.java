package com.gameapi.boot.api.mapper;

import com.gameapi.boot.api.model.vo.BankCardBindVO;
import com.gameapi.boot.api.model.vo.BankCardQueryVO;
import com.gameapi.boot.api.model.vo.BankCardReplaceVO;
import com.gameapi.boot.api.model.vo.MaskedBankVO;
import com.gameapi.user.enums.BankBindStatus;
import com.gameapi.user.enums.BankReviewStatus;
import com.gameapi.user.model.dto.BankCardBindResultDTO;
import com.gameapi.user.model.dto.BankCardReplaceResultDTO;
import com.gameapi.user.model.dto.BankCardViewDTO;
import com.gameapi.user.model.dto.MaskedBankDTO;
import java.util.Locale;

/** 将银行卡服务结果映射为 C 端响应。 */
public final class BankCardVoMapper {

    private BankCardVoMapper() {
        // 禁止实例化。
    }

    /**
     * 组装查询响应。
     *
     * @param view 绑卡视图
     * @return 查询响应
     */
    public static BankCardQueryVO toQueryVo(BankCardViewDTO view) {
        return BankCardQueryVO.builder()
                .bankBindStatus(bindStatusCode(view.getBankBindStatus()))
                .reviewStatus(reviewStatusCode(view.getReviewStatus()))
                .bankCardId(view.getBankCardId())
                .maskedBank(toMaskedVo(view.getMaskedBank()))
                .reviewId(view.getReviewId())
                .build();
    }

    /**
     * 组装首次绑定响应。
     *
     * @param result 绑定结果
     * @return 绑定响应
     */
    public static BankCardBindVO toBindVo(BankCardBindResultDTO result) {
        return BankCardBindVO.builder()
                .bankCardId(result.getBankCardId())
                .status(result.getStatus())
                .build();
    }

    /**
     * 组装更换申请响应。
     *
     * @param result 申请结果
     * @return 申请响应
     */
    public static BankCardReplaceVO toReplaceVo(BankCardReplaceResultDTO result) {
        return BankCardReplaceVO.builder()
                .reviewId(result.getReviewId())
                .status(result.getStatus())
                .build();
    }

    private static MaskedBankVO toMaskedVo(MaskedBankDTO masked) {
        if (masked == null) {
            return null;
        }
        return MaskedBankVO.builder()
                .holderMasked(masked.getHolderMasked())
                .bankName(masked.getBankName())
                .routingMasked(masked.getRoutingMasked())
                .accountMasked(masked.getAccountMasked())
                .build();
    }

    private static String bindStatusCode(BankBindStatus status) {
        return status.name().toLowerCase(Locale.ROOT);
    }

    private static String reviewStatusCode(BankReviewStatus status) {
        return status.name().toLowerCase(Locale.ROOT);
    }
}
