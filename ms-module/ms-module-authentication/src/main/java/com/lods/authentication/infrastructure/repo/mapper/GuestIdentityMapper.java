package com.lods.authentication.infrastructure.repo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lods.authentication.infrastructure.model.guest.GuestIdentityRow;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GuestIdentityMapper extends BaseMapper<GuestIdentityRow> {
}
