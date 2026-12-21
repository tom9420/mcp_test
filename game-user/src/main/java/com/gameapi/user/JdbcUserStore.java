package com.gameapi.user;

import com.gameapi.common.UtcTimes;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * User-db persistence. Registration writes only the user database.
 */
public final class JdbcUserStore implements UserStore {

    private final JdbcTemplate jdbc;
    private final AtomicLong ids = new AtomicLong(System.currentTimeMillis());

    public JdbcUserStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UserRecord create(String loginName, String passwordHash) {
        long userId = ids.incrementAndGet();
        Timestamp now = Timestamp.from(UtcTimes.now());
        jdbc.update(
                "INSERT INTO user_account (user_id, login_name, status, register_ip, created_at, updated_at) "
                        + "VALUES (?, ?, 1, NULL, ?, ?)",
                userId, loginName, now, now);
        jdbc.update(
                "INSERT INTO user_profile (user_id, nickname, avatar_url, updated_at) VALUES (?, NULL, NULL, ?)",
                userId, now);
        if (passwordHash != null) {
            jdbc.update(
                    "INSERT INTO user_credential (user_id, password_hash, password_algo, updated_at) "
                            + "VALUES (?, ?, ?, ?)",
                    userId, passwordHash, PasswordHasher.ALGO, now);
        }
        return new UserRecord(userId, loginName, 1);
    }

    @Override
    public Optional<UserRecord> findById(long userId) {
        return jdbc.query(
                "SELECT user_id, login_name, status FROM user_account WHERE user_id = ?",
                rs -> {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(new UserRecord(
                            rs.getLong("user_id"), rs.getString("login_name"), rs.getInt("status")));
                },
                userId);
    }

    @Override
    public Optional<String> findPasswordHash(long userId) {
        return jdbc.query(
                "SELECT password_hash FROM user_credential WHERE user_id = ?",
                rs -> rs.next() ? Optional.ofNullable(rs.getString("password_hash")) : Optional.empty(),
                userId);
    }
}
