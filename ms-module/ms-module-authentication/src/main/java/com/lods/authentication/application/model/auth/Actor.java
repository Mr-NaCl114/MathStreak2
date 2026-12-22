package com.lods.authentication.application.model.auth;

import com.lods.authentication.domain.model.token.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/** 应用用例操作者，不依赖 Web 或基础设施身份类型。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Actor {

    private Long subjectId;
    private SubjectType subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private String jti;
    private String displayName;
    private Set<String> permissions;
}
