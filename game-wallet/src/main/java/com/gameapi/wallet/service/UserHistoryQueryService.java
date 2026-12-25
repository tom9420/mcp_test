package com.gameapi.wallet.service;

import com.gameapi.wallet.constant.WalletQueryLimits;
import com.gameapi.wallet.enums.UserTransactionType;
import com.gameapi.wallet.model.dto.TxPageDTO;
import com.gameapi.wallet.model.dto.UserTxItemDTO;
import com.gameapi.wallet.model.dto.UserTxQueryCommand;
import com.gameapi.wallet.service.WalletQueryWindow.Window;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 查询当前用户个人中心交易记录。 */
final class UserHistoryQueryService {

    private final WalletQueryStore queryStore;
    private final UserRedeemQuery redeemQuery;
    private final UserGameQuery gameQuery;

    UserHistoryQueryService(WalletQueryStore queryStore, GameCatalogLookup catalogLookup) {
        this.queryStore = queryStore;
        this.redeemQuery = new UserRedeemQuery(queryStore);
        this.gameQuery = new UserGameQuery(queryStore, catalogLookup);
    }

    /**
     * 查询当前用户个人中心交易记录。
     *
     * @param command 查询命令
     * @return 分页记录
     */
    TxPageDTO<UserTxItemDTO> userTransactions(UserTxQueryCommand command) {
        WalletQueryAccount.require(queryStore, command.getUserId());
        int page = WalletQueryWindow.pageOf(command.getPage());
        int pageSize = WalletQueryWindow.pageSizeOf(command.getPageSize());
        UserTransactionType type = parseUserType(command.getType());
        if (type != null && type.emptyInBatchOne()) {
            return WalletQueryPages.emptyPage(page, pageSize);
        }
        if (WalletQueryLimits.hasText(command.getGameCategory())) {
            return gameCategoryEmpty(type, page, pageSize, command);
        }
        Window window = WalletQueryWindow.resolve(command.getStart(), command.getEnd());
        return WalletQueryPages.slice(loadUserItems(command, type, window), page, pageSize);
    }

    private TxPageDTO<UserTxItemDTO> gameCategoryEmpty(
            UserTransactionType type, int page, int pageSize, UserTxQueryCommand command) {
        if (type == UserTransactionType.GAME) {
            return WalletQueryPages.emptyPage(page, pageSize);
        }
        Window window = WalletQueryWindow.resolve(command.getStart(), command.getEnd());
        if (type == null) {
            return WalletQueryPages.slice(redeemQuery.load(command, window), page, pageSize);
        }
        return WalletQueryPages.slice(loadUserItems(command, type, window), page, pageSize);
    }

    private List<UserTxItemDTO> loadUserItems(UserTxQueryCommand command, UserTransactionType type, Window window) {
        List<UserTxItemDTO> items = new ArrayList<>();
        if (type == null || type == UserTransactionType.REDEEM) {
            items.addAll(redeemQuery.load(command, window));
        }
        if (type == null || type == UserTransactionType.GAME) {
            items.addAll(gameQuery.load(command, window));
        }
        items.sort(Comparator.comparing(UserTxItemDTO::getCreatedAt).reversed());
        return items;
    }

    private static UserTransactionType parseUserType(String type) {
        if (!WalletQueryLimits.hasText(type)) {
            return null;
        }
        try {
            return UserTransactionType.valueOf(type);
        } catch (IllegalArgumentException ex) {
            throw WalletQueryWindow.badRequest(ex);
        }
    }
}
