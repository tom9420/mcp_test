package com.gameapi.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.login.mapper.UserOauthBindingMapper;
import com.gameapi.user.model.dto.OauthAccountCommandDTO;
import com.gameapi.user.model.dto.UserRecord;
import com.gameapi.user.model.entity.UserOauthBindingEntity;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

/** 第三方绑定的单表读写。只按 provider 与平台用户 ID 匹配。 */
final class PlusOauthBindingAccess {

    private final UserOauthBindingMapper oauthMapper;
    private final TransactionTemplate transactionTemplate;
    private final UserLoginAccountStore loginAccountStore;

    /**
     * 构造绑定访问。
     *
     * @param oauthMapper 绑定 Mapper
     * @param transactionTemplate 事务模板
     * @param loginAccountStore 登录身份存储
     */
    PlusOauthBindingAccess(
            UserOauthBindingMapper oauthMapper,
            TransactionTemplate transactionTemplate,
            UserLoginAccountStore loginAccountStore) {
        this.oauthMapper = oauthMapper;
        this.transactionTemplate = transactionTemplate;
        this.loginAccountStore = loginAccountStore;
    }

    Optional<Long> findUserId(OauthProvider provider, String providerUserId) {
        UserOauthBindingEntity row = oauthMapper.selectOne(bindingQuery(provider, providerUserId));
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(row.getUserId());
    }

    List<OauthProvider> listProviders(long userId) {
        LambdaQueryWrapper<UserOauthBindingEntity> query = new LambdaQueryWrapper<>();
        query.select(UserOauthBindingEntity::getProvider).eq(UserOauthBindingEntity::getUserId, userId);
        List<UserOauthBindingEntity> rows = oauthMapper.selectList(query);
        List<OauthProvider> providers = new ArrayList<>(rows.size());
        for (UserOauthBindingEntity row : rows) {
            OauthProvider provider = OauthProvider.fromRaw(row.getProvider());
            if (provider != null) {
                providers.add(provider);
            }
        }
        return List.copyOf(providers);
    }

    long createAccount(OauthAccountCommandDTO command) {
        try {
            Long created = transactionTemplate.execute(status -> insertOauth(command));
            if (created == null) {
                throw new IllegalStateException("oauth account insert returned empty");
            }
            return created;
        } catch (DuplicateKeyException ex) {
            return findUserId(command.currentProvider(), command.platformUserId())
                    .orElseThrow(() -> missingBinding(ex));
        }
    }

    private long insertOauth(OauthAccountCommandDTO command) {
        Optional<Long> existing = findUserId(command.currentProvider(), command.platformUserId());
        if (existing.isPresent()) {
            return existing.get();
        }
        UserRecord created = loginAccountStore.createOauthAccount();
        insertBinding(created.getUserId(), command);
        return created.getUserId();
    }

    private void insertBinding(long userId, OauthAccountCommandDTO command) {
        LocalDateTime now = LocalDateTime.ofInstant(UtcTimes.now(), ZoneOffset.UTC);
        UserOauthBindingEntity row = new UserOauthBindingEntity();
        row.setUserId(userId);
        row.setProvider(command.providerCode());
        row.setProviderUserId(command.platformUserId());
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        oauthMapper.insert(row);
    }

    private static LambdaQueryWrapper<UserOauthBindingEntity> bindingQuery(
            OauthProvider provider, String providerUserId) {
        LambdaQueryWrapper<UserOauthBindingEntity> query = new LambdaQueryWrapper<>();
        query.select(UserOauthBindingEntity::getUserId, UserOauthBindingEntity::getProvider)
                .eq(UserOauthBindingEntity::getProvider, provider.name())
                .eq(UserOauthBindingEntity::getProviderUserId, providerUserId);
        return query;
    }

    private static IllegalStateException missingBinding(DuplicateKeyException cause) {
        return new IllegalStateException("oauth binding missing after conflict", cause);
    }
}
