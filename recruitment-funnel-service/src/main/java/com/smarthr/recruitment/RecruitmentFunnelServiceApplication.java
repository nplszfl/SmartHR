package com.smarthr.recruitment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class RecruitmentFunnelServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(RecruitmentFunnelServiceApplication.class, args);
    }
}