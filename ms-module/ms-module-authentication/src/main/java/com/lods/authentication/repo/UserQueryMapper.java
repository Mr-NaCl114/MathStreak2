package com.lods.authentication.repo;

import com.lods.authentication.domain.model.UserSummaryRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserQueryMapper {

    List<UserSummaryRow> selectPage(@Param("keyword") String keyword,
                                    @Param("offset") int offset,
                                    @Param("limit") int limit);

    long countUsers(@Param("keyword") String keyword);
}
