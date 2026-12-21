package com.gameapi.boot.debit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.gameapi")
public class DebitApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(DebitApiApplication.class, args);
    }
}
