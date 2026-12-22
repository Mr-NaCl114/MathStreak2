package com.lods.authentication.infrastructure.model.audit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lods.authentication.domain.model.audit.SecurityLogEventType;
import com.lods.authentication.domain.model.audit.SecurityLogResult;
import com.lods.authentication.domain.model.token.SubjectType;
import lombok.Data;

import java.time.LocalDateTime;

/** 安全日志表持久化行；仅用于 MyBatis 写入。 */
@Data
@TableName("ms_auth_security_log")
public class SecurityLogRow {

    @TableId(type = IdType.ASSIGN_ID)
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
