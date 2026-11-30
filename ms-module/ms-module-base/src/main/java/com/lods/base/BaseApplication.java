package com.lods.base;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BaseApplication {

    static void main(String[] args) {
        SpringApplication.run(BaseApplication.class, args);
        System.out.println("========================= Base Init Done =========================");
    }

}
