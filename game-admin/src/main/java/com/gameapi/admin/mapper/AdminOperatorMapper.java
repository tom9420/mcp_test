package com.gameapi.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gameapi.admin.model.entity.AdminOperatorEntity;
import org.apache.ibatis.annotations.Mapper;

/** admin_operator 单表访问。 */
@Mapper
public interface AdminOperatorMapper extends BaseMapper<AdminOperatorEntity> {
    // 仅使用 BaseMapper 提供的单表方法。
}
