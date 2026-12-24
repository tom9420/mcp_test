package com.gameapi.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gameapi.user.mapper.UserAccountMapper;
import com.gameapi.user.mapper.UserCredentialMapper;
import com.gameapi.user.mapper.UserProfileMapper;
import com.gameapi.user.model.dto.UserProfileRecordDTO;
import com.gameapi.user.model.entity.UserAccountEntity;
import com.gameapi.user.model.entity.UserCredentialEntity;
import com.gameapi.user.model.entity.UserProfileEntity;
import java.util.Optional;

/** 通过 MyBatis-Plus 按主键读取个人中心资料。凭证查询不选出密码哈希。 */
public final class PlusUserProfileQueryStore implements UserProfileQueryStore {

    private final UserAccountMapper accountMapper;
    private final UserProfileMapper profileMapper;
    private final UserCredentialMapper credentialMapper;

    /**
     * 构造资料查询存储。
     *
     * @param accountMapper 账户 Mapper
     * @param profileMapper 资料 Mapper
     * @param credentialMapper 凭证 Mapper
     */
    public PlusUserProfileQueryStore(
            UserAccountMapper accountMapper, UserProfileMapper profileMapper, UserCredentialMapper credentialMapper) {
        this.accountMapper = accountMapper;
        this.profileMapper = profileMapper;
        this.credentialMapper = credentialMapper;
    }

    /**
     * 按用户 ID 读取资料、身份与是否已设密码。
     *
     * @param userId 用户 ID
     * @return 资料记录
     */
    @Override
    public Optional<UserProfileRecordDTO> findByUserId(long userId) {
        UserAccountEntity account = accountMapper.selectOne(accountQuery(userId));
        if (account == null) {
            return Optional.empty();
        }
        UserProfileEntity profile = profileMapper.selectOne(profileQuery(userId));
        UserCredentialEntity credential = credentialMapper.selectOne(credentialQuery(userId));
        return Optional.of(toRecord(account, profile, credential));
    }

    private static UserProfileRecordDTO toRecord(
            UserAccountEntity account, UserProfileEntity profile, UserCredentialEntity credential) {
        return UserProfileRecordDTO.builder()
                .userId(account.getUserId())
                .registerMethod(account.getRegisterMethod())
                .status(account.getStatus() == null ? 0 : account.getStatus())
                .phone(blankToNull(account.getPhone()))
                .email(blankToNull(account.getEmail()))
                .nickname(profile == null ? null : blankToNull(profile.getNickname()))
                .avatarUrl(profile == null ? null : blankToNull(profile.getAvatarUrl()))
                .passwordSet(credential != null)
                .passwordUpdatedAt(credential == null ? null : credential.passwordChangedAt())
                .build();
    }

    private static LambdaQueryWrapper<UserAccountEntity> accountQuery(long userId) {
        LambdaQueryWrapper<UserAccountEntity> query = new LambdaQueryWrapper<>();
        query.select(
                        UserAccountEntity::getUserId,
                        UserAccountEntity::getRegisterMethod,
                        UserAccountEntity::getCountryCode,
                        UserAccountEntity::getPhone,
                        UserAccountEntity::getEmail,
                        UserAccountEntity::getStatus)
                .eq(UserAccountEntity::getUserId, userId);
        return query;
    }

    private static LambdaQueryWrapper<UserProfileEntity> profileQuery(long userId) {
        LambdaQueryWrapper<UserProfileEntity> query = new LambdaQueryWrapper<>();
        query.select(UserProfileEntity::getUserId, UserProfileEntity::getNickname, UserProfileEntity::getAvatarUrl)
                .eq(UserProfileEntity::getUserId, userId);
        return query;
    }

    private static LambdaQueryWrapper<UserCredentialEntity> credentialQuery(long userId) {
        LambdaQueryWrapper<UserCredentialEntity> query = new LambdaQueryWrapper<>();
        query.select(UserCredentialEntity::getUserId, UserCredentialEntity::getUpdatedAt)
                .eq(UserCredentialEntity::getUserId, userId);
        return query;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}
