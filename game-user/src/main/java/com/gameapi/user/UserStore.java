package com.gameapi.user;

import java.util.Optional;

/**
 * User persistence. Production uses the user MySQL database.
 */
public interface UserStore {

    UserRecord create(String loginName, String passwordHash);

    Optional<UserRecord> findById(long userId);

    Optional<String> findPasswordHash(long userId);
}
