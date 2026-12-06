package com.lods.authentication.application.assembler;

import com.lods.authentication.domain.model.SecurityLog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.time.LocalDateTime;

/**
 * 安全事件日志的组装：只追加，不回填。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SecurityLogAssembler {

    @Mapping(target = "id", ignore = true)
    SecurityLog toLog(String eventType, String subjectType, Long subjectId, String identifier,
                      Long operatorId, String result, String reason, String detail,
                      String ip, String userAgent, LocalDateTime createdAt);
}
