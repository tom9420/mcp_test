package com.gameapi.boot.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** C 端 API 启动类。 */
@SpringBootApplication(scanBasePackages = "com.gameapi")
public final class GameApiApplication {
    private GameApiApplication() {
        // 禁止实例化。
    }

    /**
     * 启动应用。
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(GameApiApplication.class, args);
    }
}
