package com.example.concurrency;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class ConcurrencyMasteryApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConcurrencyMasteryApplication.class, args);
    }
}

