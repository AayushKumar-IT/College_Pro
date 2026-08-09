package com.studguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class StudguardApplication {
    public static void main(String[] args) {
        SpringApplication.run(StudguardApplication.class, args);
        System.out.println("==========================================");
        System.out.println("🛡️ StudGuard Backend Started Successfully!");
        System.out.println("📍 API URL: http://localhost:9192");
        System.out.println("==========================================");
    }
}