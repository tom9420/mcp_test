package com.gameapi.boot.ingest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.gameapi")
public class IngestApiApplication {
    private IngestApiApplication() {
    }

    public static void main(String[] args) {
        SpringApplication.run(IngestApiApplication.class, args);
    }
}
