package com.gameapi.boot.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.gameapi")
public class GameApiApplication {
    private GameApiApplication() {
    }

    public static void main(String[] args) {
        SpringApplication.run(GameApiApplication.class, args);
    }
}
