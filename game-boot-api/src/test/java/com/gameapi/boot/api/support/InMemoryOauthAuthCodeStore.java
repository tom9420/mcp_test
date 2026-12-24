package com.gameapi.boot.api.support;

import com.gameapi.user.service.OauthAuthCodeStore;
import java.util.HashSet;
import java.util.Set;

/** 测试用内存授权码一次性消费存储。 */
public final class InMemoryOauthAuthCodeStore implements OauthAuthCodeStore {

    private final Set<String> used = new HashSet<>();

    /** 清空已消费记录。 */
    public void reset() {
        used.clear();
    }

    @Override
    public boolean consumeOnce(String codeHash, String stateHash) {
        if (used.contains(codeHash) || used.contains(stateHash)) {
            return false;
        }
        used.add(codeHash);
        used.add(stateHash);
        return true;
    }

    @Override
    public void ping() {
        // 内存存储始终可用。
    }
}
