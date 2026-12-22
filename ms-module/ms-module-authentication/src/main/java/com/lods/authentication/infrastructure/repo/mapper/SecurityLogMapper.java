package com.lods.authentication.infrastructure.repo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lods.authentication.infrastructure.model.audit.SecurityLogRow;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SecurityLogMapper extends BaseMapper<SecurityLogRow> {
}
