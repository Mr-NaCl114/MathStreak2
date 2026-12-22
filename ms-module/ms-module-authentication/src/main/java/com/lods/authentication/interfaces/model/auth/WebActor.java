package com.lods.authentication.interfaces.model.auth;

import com.lods.authentication.domain.model.token.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/** 接口层当前请求操作者，由 application 会话结果转换而来。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebActor {

    private Long subjectId;
    private SubjectType subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private String jti;
    private String displayName;
    private Set<String> permissions;
}
