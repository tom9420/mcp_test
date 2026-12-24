package com.gameapi.wallet.service;

import com.gameapi.wallet.constant.WalletQueryLimits;
import com.gameapi.wallet.model.dto.UserTxItemDTO;
import com.gameapi.wallet.model.dto.UserTxQueryCommand;
import com.gameapi.wallet.model.dto.VendorTxOrderRow;
import com.gameapi.wallet.model.dto.WalletGameOrderQuery;
import com.gameapi.wallet.model.dto.WalletLedgerBalanceRow;
import com.gameapi.wallet.service.WalletQueryWindow.Window;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 读取个人中心 Game 局记录。 */
final class UserGameQuery {

    private final WalletQueryStore queryStore;
    private final GameCatalogLookup catalogLookup;

    UserGameQuery(WalletQueryStore queryStore, GameCatalogLookup catalogLookup) {
        this.queryStore = queryStore;
        this.catalogLookup = catalogLookup;
    }

    /**
     * 读取时间窗内按局聚合的 Game 记录。
     *
     * @param command 查询命令
     * @param window 时间窗
     * @return Game 记录
     */
    List<UserTxItemDTO> load(UserTxQueryCommand command, Window window) {
        List<Long> gameIds = gameIdsOf(command.getGameName());
        if (WalletQueryLimits.hasText(command.getGameName()) && gameIds.isEmpty()) {
            return List.of();
        }
        WalletGameOrderQuery query = WalletGameOrderQuery.builder()
                .userId(command.getUserId())
                .startAt(window.startLocal())
                .endAt(window.endLocal())
                .gameIds(gameIds.isEmpty() ? null : gameIds)
                .limit(WalletQueryLimits.GAME_ORDER_SCAN_MAX)
                .build();
        List<VendorTxOrderRow> orders = queryStore.listVendorOrders(query);
        Map<Long, WalletLedgerBalanceRow> balances = loadBalances(command.getUserId(), orders);
        Map<Long, String> names = catalogLookup.findNamesByIds(gameIdsOf(orders));
        return GameRoundAssembler.assemble(orders, balances, names, command.getStatus());
    }

    private Map<Long, WalletLedgerBalanceRow> loadBalances(long userId, List<VendorTxOrderRow> orders) {
        Set<Long> ids = new HashSet<>();
        for (VendorTxOrderRow order : orders) {
            Long ledgerId = ledgerIdOf(order);
            if (ledgerId != null) {
                ids.add(ledgerId);
            }
        }
        Map<Long, WalletLedgerBalanceRow> balances = new HashMap<>();
        for (WalletLedgerBalanceRow row : queryStore.listLedgerBalances(userId, new ArrayList<>(ids))) {
            balances.put(row.getLedgerId(), row);
        }
        return balances;
    }

    private static List<Long> gameIdsOf(List<VendorTxOrderRow> orders) {
        Set<Long> ids = new HashSet<>();
        for (VendorTxOrderRow order : orders) {
            Long gameId = gameIdOf(order);
            if (gameId != null) {
                ids.add(gameId);
            }
        }
        return new ArrayList<>(ids);
    }

    private List<Long> gameIdsOf(String gameName) {
        if (!WalletQueryLimits.hasText(gameName)) {
            return List.of();
        }
        return catalogLookup.findIdsByName(gameName, WalletQueryLimits.GAME_ID_IN_MAX);
    }

    private static Long ledgerIdOf(VendorTxOrderRow order) {
        return order.getWalletLedgerId();
    }

    private static Long gameIdOf(VendorTxOrderRow order) {
        return order.getGameId();
    }
}
