package com.lods.authentication.infrastructure.model.audit;

import com.lods.authentication.domain.model.audit.SecurityLogEventType;
import com.lods.authentication.domain.model.audit.SecurityLogResult;
import com.lods.authentication.domain.model.token.SubjectType;
import lombok.Data;

import java.time.LocalDateTime;

/** 安全日志仓储输入记录。 */
@Data
public class SecurityLogRecord {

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
