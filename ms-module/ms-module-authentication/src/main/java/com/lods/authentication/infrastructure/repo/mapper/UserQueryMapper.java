package com.lods.authentication.infrastructure.repo.mapper;

import com.lods.authentication.infrastructure.model.user.UserSummaryRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserQueryMapper {

    List<UserSummaryRow> selectPage(@Param("keyword") String keyword,
                                    @Param("offset") int offset,
                                    @Param("limit") int limit);

    long countUsers(@Param("keyword") String keyword);

    /** 指定角色中仍有用户的角色编码，用于删除角色前的占用校验 */
    List<String> selectRoleCodesInUse(@Param("roleCodes") List<String> roleCodes);
}
