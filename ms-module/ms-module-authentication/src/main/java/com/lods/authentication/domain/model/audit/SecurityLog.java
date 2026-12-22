package com.lods.authentication.domain.model.audit;

import com.lods.authentication.domain.model.audit.SecurityLogEventType;
import com.lods.authentication.domain.model.audit.SecurityLogResult;
import com.lods.authentication.domain.model.token.SubjectType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SecurityLog {

    private Long id;

    private SecurityLogEventType eventType;
    private SubjectType subjectType;
    private Long subjectId;
    private String identifier;
    private Long operatorId;
    private SecurityLogResult result;
    private String reason;
    private String detail;
    private String ip;
    private String userAgent;
    private LocalDateTime createdAt;
}
