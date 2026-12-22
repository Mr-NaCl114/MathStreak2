package com.lods.gateway.infrastructure.model.authorization;

import com.lods.gateway.model.SubjectType;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data payload returned by Authentication's internal introspection endpoint.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthIntrospectionPayload {
    private Long subjectId;
    private SubjectType subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private Set<String> permissions;
}
