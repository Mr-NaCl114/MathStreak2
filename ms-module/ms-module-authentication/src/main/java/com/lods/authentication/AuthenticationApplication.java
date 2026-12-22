package com.lods.authentication;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@MapperScan("com.lods.authentication.infrastructure.repo.mapper")
@ConfigurationPropertiesScan("com.lods.authentication.infrastructure.config")
public class AuthenticationApplication {

    static void main(String[] args) {
        SpringApplication.run(AuthenticationApplication.class, args);
        System.out.println("\n========================= Authentication Init Done =========================\n");
    }

}
