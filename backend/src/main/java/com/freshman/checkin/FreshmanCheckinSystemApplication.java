package com.freshman.checkin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.freshman.checkin.mapper")
public class FreshmanCheckinSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(FreshmanCheckinSystemApplication.class, args);
    }
}
