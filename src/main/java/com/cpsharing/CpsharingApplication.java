package com.cpsharing;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.cpsharing.mapper")
public class CpsharingApplication {
    public static void main(String[] args) {
        SpringApplication.run(CpsharingApplication.class, args);
    }
}
