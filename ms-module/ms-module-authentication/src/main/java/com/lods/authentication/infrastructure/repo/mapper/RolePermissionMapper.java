package com.lods.authentication.infrastructure.repo.mapper;

import com.lods.authentication.domain.model.role.RoleStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RolePermissionMapper {

    /** 含角色继承后的有效权限 */
    List<String> selectEffectiveByRole(@Param("roleCode") String roleCode,
                                       @Param("activeStatus") RoleStatus activeStatus);

    /** 引用了指定权限点的角色，用于删除权限点前的占用校验 */
    List<String> selectRolesByPermissionCodes(@Param("codes") List<String> codes);

    /** 仅该角色自身配置的权限，用于管理页回显 */
    List<String> selectOwnByRole(@Param("roleCode") String roleCode);

    int deleteByRole(@Param("roleCode") String roleCode);

    int insertBatch(@Param("roleCode") String roleCode,
                    @Param("permissionCodes") List<String> permissionCodes);

    /** 角色权限变更后，让该角色下所有用户的旧令牌失效 */
    int bumpPermissionVersionByRole(@Param("roleCode") String roleCode);
}
