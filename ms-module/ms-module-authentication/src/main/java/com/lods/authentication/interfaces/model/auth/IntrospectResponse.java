package com.lods.authentication.interfaces.model.auth;

import com.lods.authentication.domain.model.token.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

/**
 * Minimal authentication snapshot consumed only by trusted infrastructure callers.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntrospectResponse {
    private Long subjectId;
    private SubjectType subjectType;
    private String roleCode;
    private Integer permissionVersion;
    private Set<String> permissions;

}
