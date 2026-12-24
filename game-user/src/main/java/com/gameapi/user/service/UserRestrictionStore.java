package com.gameapi.user.service;

import com.gameapi.user.enums.UserRestrictionType;
import com.gameapi.user.model.dto.UserRestrictionCommandDTO;
import com.gameapi.user.model.dto.UserRestrictionRecordDTO;
import com.gameapi.user.model.dto.UserRestrictionSavedDTO;
import java.util.List;

/** 账号限制读写。生产使用用户 MySQL 库。 */
public interface UserRestrictionStore {

    /**
     * 在用户行锁内施加或解除限制。
     *
     * @param command 规范化命令
     * @return 写入结果
     */
    UserRestrictionSavedDTO apply(UserRestrictionCommandDTO command);

    /**
     * 读取用户当前仍有效的限制。
     *
     * @param userId 用户 ID
     * @return 有效限制
     */
    List<UserRestrictionRecordDTO> listActive(long userId);

    /**
     * 判断用户是否存在指定类型的有效限制。
     *
     * @param userId 用户 ID
     * @param restrictionType 限制类型
     * @return 有效时返回 true
     */
    boolean hasActive(long userId, UserRestrictionType restrictionType);
}
