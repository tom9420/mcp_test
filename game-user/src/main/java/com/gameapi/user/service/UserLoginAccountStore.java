package com.gameapi.user.service;

import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.UserRecord;
import java.util.Optional;

/** 登录身份查找与第三方开户。复用 T05 的手机号、邮箱列，不另建身份表。 */
public interface UserLoginAccountStore {

    /**
     * 按规范化国家码与手机号查找登录账户。
     *
     * @param countryCode 规范化国家码
     * @param phone 规范化手机号
     * @return 登录账户
     */
    Optional<LoginAccountDTO> findLoginByPhone(String countryCode, String phone);

    /**
     * 按小写邮箱查找登录账户。
     *
     * @param email 小写邮箱
     * @return 登录账户
     */
    Optional<LoginAccountDTO> findLoginByEmail(String email);

    /**
     * 按用户 ID 读取登录账户身份。
     *
     * @param userId 用户 ID
     * @return 登录账户
     */
    Optional<LoginAccountDTO> findLoginById(long userId);

    /**
     * 第三方首次登录创建账号。不写手机号、邮箱或密码。
     *
     * @return 用户记录
     */
    UserRecord createOauthAccount();

    /**
     * 写入或覆盖密码哈希。测试夹具与后续设密共用。
     *
     * @param userId 用户 ID
     * @param passwordHash 密码哈希
     */
    void savePasswordHash(long userId, String passwordHash);

    /**
     * 首次绑定手机号。已绑定或号码被占用时失败。
     *
     * @param userId 用户 ID
     * @param countryCode 规范化国家码
     * @param phone 规范化手机号
     */
    void bindPhone(long userId, String countryCode, String phone);
}
