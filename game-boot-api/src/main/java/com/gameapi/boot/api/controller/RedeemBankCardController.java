package com.gameapi.boot.api.controller;

import com.gameapi.boot.api.mapper.BankCardVoMapper;
import com.gameapi.boot.api.model.request.BankCardBindRequest;
import com.gameapi.boot.api.model.request.BankCardReplaceRequest;
import com.gameapi.boot.api.model.vo.BankCardBindVO;
import com.gameapi.boot.api.model.vo.BankCardQueryVO;
import com.gameapi.boot.api.model.vo.BankCardReplaceVO;
import com.gameapi.boot.api.web.CurrentUserId;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.model.dto.BankCardBindCommandDTO;
import com.gameapi.user.model.dto.BankCardReplaceCommandDTO;
import com.gameapi.user.service.BankCardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 用户侧查询绑卡、首次绑定与更换申请。用户只从 Token 读取。 */
@RestController
@RequiredArgsConstructor
public class RedeemBankCardController {

    private final BankCardService bankCardService;

    /**
     * 查询当前用户绑卡状态。
     *
     * @param userId 当前用户
     * @return 绑卡视图
     */
    @GetMapping("/api/redeem/bank-card")
    public ApiResponse<BankCardQueryVO> query(@CurrentUserId long userId) {
        return ApiResponse.ok(BankCardVoMapper.toQueryVo(bankCardService.query(userId)));
    }

    /**
     * 首次绑定银行卡。
     *
     * @param userId 当前用户
     * @param body 绑定请求
     * @return 绑定结果
     */
    @PostMapping("/api/redeem/bank-card/bind")
    public ApiResponse<BankCardBindVO> bind(@CurrentUserId long userId, @Valid @RequestBody BankCardBindRequest body) {
        return ApiResponse.ok(BankCardVoMapper.toBindVo(bankCardService.bind(BankCardBindCommandDTO.builder()
                .userId(userId)
                .holder(body.getHolder())
                .bankName(body.getBankName())
                .routingNumber(body.getRoutingNumber())
                .accountNumber(body.getAccountNumber())
                .build())));
    }

    /**
     * 提交解绑或更换申请。
     *
     * @param userId 当前用户
     * @param body 申请请求
     * @return 申请结果
     */
    @PostMapping("/api/redeem/bank-card/replace-request")
    public ApiResponse<BankCardReplaceVO> replaceRequest(
            @CurrentUserId long userId, @Valid @RequestBody BankCardReplaceRequest body) {
        return ApiResponse.ok(
                BankCardVoMapper.toReplaceVo(bankCardService.replaceRequest(BankCardReplaceCommandDTO.builder()
                        .userId(userId)
                        .bankCardId(body.getBankCardId())
                        .reason(body.getReason())
                        .build())));
    }
}
