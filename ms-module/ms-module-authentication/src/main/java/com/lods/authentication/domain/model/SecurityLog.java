package com.lods.authentication.domain.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ms_auth_security_log")
public class SecurityLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String eventType;
    private String subjectType;
    private Long subjectId;
    private String identifier;
    private Long operatorId;
    private String result;
    private String reason;
    private String detail;
    private String ip;
    private String userAgent;
    private LocalDateTime createdAt;
}
