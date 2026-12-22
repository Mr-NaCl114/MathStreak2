package com.lods.authentication.infrastructure.repo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lods.authentication.infrastructure.model.token.AuthTokenRow;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuthTokenMapper extends BaseMapper<AuthTokenRow> {
}
