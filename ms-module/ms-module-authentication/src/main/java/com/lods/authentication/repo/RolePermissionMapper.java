package com.lods.authentication.repo;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RolePermissionMapper {

    /** 含角色继承后的有效权限 */
    List<String> selectEffectiveByRole(@Param("roleCode") String roleCode);

    /** 仅该角色自身配置的权限，用于管理页回显 */
    List<String> selectOwnByRole(@Param("roleCode") String roleCode);

    int deleteByRole(@Param("roleCode") String roleCode);

    int insertBatch(@Param("roleCode") String roleCode,
                    @Param("permissionCodes") List<String> permissionCodes);

    /** 角色权限变更后，让该角色下所有用户的旧令牌失效 */
    int bumpPermissionVersionByRole(@Param("roleCode") String roleCode);
}
