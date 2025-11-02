package com.storycraft;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.storycraft.mapper")
public class StorycraftApplication {
    public static void main(String[] args) {
        SpringApplication.run(StorycraftApplication.class, args);
    }
}