package com.lods.gateway.infrastructure.model.authorization;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Common response envelope used by the Authentication module.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthIntrospectionEnvelope {
    private String code;
    private String msg;
    private String tid;
    private AuthIntrospectionPayload data;
}
