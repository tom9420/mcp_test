package com.gameapi.user.login.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.user.model.entity.UserDeviceEntity;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** user_device 单表访问。 */
@Mapper
public interface UserDeviceMapper extends BaseMapper<UserDeviceEntity> {

    /**
     * 按用户与设备唯一键原子写入或更新最近登录。
     *
     * @param userId 用户 ID
     * @param deviceId 设备号
     * @param platform 客户端平台
     * @param now 当前 UTC 时间
     * @return 影响行数
     */
    @Insert("INSERT INTO user_device (user_id, device_id, platform, last_login_at, created_at) "
            + "VALUES (#{userId}, #{deviceId}, #{platform}, #{now}, #{now}) "
            + "ON DUPLICATE KEY UPDATE platform = #{platform}, last_login_at = #{now}")
    int upsertLogin(
            @Param("userId") long userId,
            @Param("deviceId") String deviceId,
            @Param("platform") String platform,
            @Param("now") LocalDateTime now);
}
