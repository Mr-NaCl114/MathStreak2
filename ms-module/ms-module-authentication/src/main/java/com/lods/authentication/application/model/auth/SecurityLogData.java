package com.lods.authentication.application.model.auth;

import com.lods.authentication.domain.model.audit.SecurityLogEventType;
import com.lods.authentication.domain.model.audit.SecurityLogResult;
import com.lods.authentication.domain.model.token.SubjectType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 应用层安全日志写入值对象。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SecurityLogData {

    private Long id;
    private SecurityLogEventType eventType;
    private SubjectType subjectType;
    private Long subjectId;
    private String identifier;
    private Long operatorId;
    private SecurityLogResult result;
    private String reason;
    private String detail;
    private String clientIp;
    private String userAgent;
    private LocalDateTime createdAt;
}
