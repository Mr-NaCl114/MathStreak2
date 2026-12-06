package com.lods.authentication.infrastructure.repo;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lods.authentication.domain.model.AuthUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuthUserMapper extends BaseMapper<AuthUser> {
}
