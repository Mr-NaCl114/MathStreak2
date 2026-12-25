package com.lods.authentication.infrastructure.config;

import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.lods.util.SnowflakeId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * MyBatis Plus 主键生成器：将共享雪花字符串主键转换为 BIGINT/Long。
 * 核心跳转：MyBatis Plus ASSIGN_ID -> {@link SnowflakeIdentifierGenerator} -> SnowflakeId。
 */
@Component
@RequiredArgsConstructor
public class SnowflakeIdentifierGenerator implements IdentifierGenerator {

    @Override
    public Long nextId(Object entity) {
        return Long.valueOf(SnowflakeId.nextId());
    }
}
