package com.gameapi.wallet;

import com.gameapi.common.UtcTimes;
import com.gameapi.shard.PhysicalShardMapping;
import com.gameapi.shard.QualifiedTable;
import java.sql.Timestamp;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * JDBC wallet store. SQL always uses wallet_xx.table prefixes.
 */
public final class JdbcWalletStore implements WalletStore {

    private final JdbcTemplate primary0;
    private final JdbcTemplate primary1;

    public JdbcWalletStore(DataSource walletPrimary0, DataSource walletPrimary1) {
        this.primary0 = new JdbcTemplate(walletPrimary0);
        this.primary1 = new JdbcTemplate(walletPrimary1);
    }

    @Override
    public WalletSnapshot openIfAbsent(long userId) {
        JdbcTemplate jdbc = jdbc(userId);
        Timestamp now = Timestamp.from(UtcTimes.now());
        insertAccount(jdbc, userId, "GC", now);
        insertAccount(jdbc, userId, "SC", now);
        String preference = QualifiedTable.of(userId, "wallet_preference");
        jdbc.update(
                "INSERT INTO " + preference
                        + " (user_id, current_currency, updated_at) VALUES (?, 'GC', ?) "
                        + "ON DUPLICATE KEY UPDATE user_id = user_id",
                userId, now);
        return load(userId);
    }

    @Override
    public WalletSnapshot load(long userId) {
        JdbcTemplate jdbc = jdbc(userId);
        String account = QualifiedTable.of(userId, "wallet_account");
        String preference = QualifiedTable.of(userId, "wallet_preference");
        Long gc = jdbc.query(
                "SELECT available FROM " + account + " WHERE user_id = ? AND currency = 'GC'",
                rs -> rs.next() ? rs.getLong("available") : null,
                userId);
        if (gc == null) {
            return openIfAbsent(userId);
        }
        Long sc = jdbc.query(
                "SELECT available FROM " + account + " WHERE user_id = ? AND currency = 'SC'",
                rs -> rs.next() ? rs.getLong("available") : 0L,
                userId);
        Long locked = jdbc.query(
                "SELECT frozen FROM " + account + " WHERE user_id = ? AND currency = 'SC'",
                rs -> rs.next() ? rs.getLong("frozen") : 0L,
                userId);
        String currency = jdbc.query(
                "SELECT current_currency FROM " + preference + " WHERE user_id = ?",
                rs -> rs.next() ? rs.getString("current_currency") : "GC",
                userId);
        return new WalletSnapshot(userId, gc, sc == null ? 0L : sc, locked == null ? 0L : locked, currency);
    }

    @Override
    public WalletSnapshot switchCurrency(long userId, String currency) {
        openIfAbsent(userId);
        JdbcTemplate jdbc = jdbc(userId);
        String preference = QualifiedTable.of(userId, "wallet_preference");
        jdbc.update(
                "UPDATE " + preference + " SET current_currency = ?, updated_at = ? WHERE user_id = ?",
                currency, Timestamp.from(UtcTimes.now()), userId);
        return load(userId);
    }

    private void insertAccount(JdbcTemplate jdbc, long userId, String currency, Timestamp now) {
        String account = QualifiedTable.of(userId, "wallet_account");
        jdbc.update(
                "INSERT INTO " + account
                        + " (user_id, currency, available, frozen, version, status, created_at, updated_at) "
                        + "VALUES (?, ?, 0, 0, 0, 1, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE user_id = user_id",
                userId, currency, now, now);
    }

    private JdbcTemplate jdbc(long userId) {
        if (PhysicalShardMapping.PRIMARY_0.equals(PhysicalShardMapping.primaryId(userId))) {
            return primary0;
        }
        return primary1;
    }
}
