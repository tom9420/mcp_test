package com.gameapi.user.service;

import com.gameapi.user.model.dto.UserProfileRecordDTO;
import java.util.Optional;

/** 按用户主键读取个人中心资料。不返回密码哈希。 */
public interface UserProfileQueryStore {

    /**
     * 按用户 ID 读取资料、身份与是否已设密码。
     *
     * @param userId 用户 ID
     * @return 资料记录
     */
    Optional<UserProfileRecordDTO> findByUserId(long userId);
}
