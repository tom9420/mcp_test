package com.gameapi.boot.api.controller;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.model.dto.WalletExceptionActionRecord;
import com.gameapi.admin.model.dto.WalletExceptionQuery;
import com.gameapi.admin.model.dto.WalletExceptionRecord;
import com.gameapi.admin.service.WalletExceptionService;
import com.gameapi.boot.api.model.request.AdminWalletExceptionProcessRequest;
import com.gameapi.boot.api.model.vo.AdminWalletExceptionItemVO;
import com.gameapi.boot.api.model.vo.AdminWalletExceptionListVO;
import com.gameapi.boot.api.model.vo.AdminWalletExceptionProcessVO;
import com.gameapi.boot.api.web.AdminAuthFilter;
import com.gameapi.common.constant.RequestPaths;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 后台异常账务队列查询与处理记录。 */
@RestController
@RequiredArgsConstructor
public class AdminWalletExceptionController {

    private final WalletExceptionService walletExceptionService;

    /**
     * 查询异常账务队列。
     *
     * @param status 状态
     * @param userId 用户 ID
     * @param lastId 游标
     * @param pageSize 页大小
     * @param httpRequest HTTP 请求
     * @return 异常列表
     */
    @GetMapping(RequestPaths.ADMIN_WALLET_EXCEPTION_PATH)
    public ApiResponse<AdminWalletExceptionListVO> listExceptions(
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long lastId,
            @RequestParam(required = false) Integer pageSize,
            HttpServletRequest httpRequest) {
        List<WalletExceptionRecord> rows = walletExceptionService.list(
                identity(httpRequest),
                WalletExceptionQuery.builder()
                        .status(status)
                        .userId(userId)
                        .lastId(lastId)
                        .pageSize(pageSize == null ? 0 : pageSize)
                        .build());
        return ApiResponse.ok(toExceptionList(rows));
    }

    /**
     * 记录异常处理，不改余额。
     *
     * @param request 处理请求
     * @param httpRequest HTTP 请求
     * @return 处理结果
     */
    @PostMapping(RequestPaths.ADMIN_WALLET_EXCEPTION_PATH)
    public ApiResponse<AdminWalletExceptionProcessVO> processException(
            @Valid @RequestBody AdminWalletExceptionProcessRequest request, HttpServletRequest httpRequest) {
        WalletExceptionActionRecord saved = walletExceptionService.process(
                identity(httpRequest), request.getExceptionId(), request.getAction(), request.getReason());
        return ApiResponse.ok(AdminWalletExceptionProcessVO.builder()
                .processStatus(saved.getProcessStatus())
                .exceptionId(saved.getExceptionId())
                .action(saved.getAction())
                .build());
    }

    private static AdminIdentityDTO identity(HttpServletRequest httpRequest) {
        return (AdminIdentityDTO) httpRequest.getAttribute(AdminAuthFilter.IDENTITY_ATTRIBUTE);
    }

    private static AdminWalletExceptionListVO toExceptionList(List<WalletExceptionRecord> rows) {
        List<AdminWalletExceptionItemVO> items = new ArrayList<>();
        Long lastId = null;
        for (WalletExceptionRecord row : rows) {
            items.add(AdminWalletExceptionItemVO.builder()
                    .exceptionId(row.getExceptionId())
                    .userId(row.getUserId())
                    .currency(row.getCurrency())
                    .exceptionType(row.getExceptionType())
                    .status(row.getStatus())
                    .detail(row.getDetail())
                    .build());
            lastId = row.getExceptionId();
        }
        return AdminWalletExceptionListVO.builder()
                .items(List.copyOf(items))
                .lastId(lastId)
                .build();
    }
}
