package com.gameapi.boot.consumer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 消费服务启动类。本模块保留现有骨架，本轮不新增业务接口。 */
@SpringBootApplication(scanBasePackages = "com.gameapi")
public final class ConsumerApplication {
    private ConsumerApplication() {
        // 禁止实例化。
    }

    /**
     * 启动应用。
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(ConsumerApplication.class, args);
    }
}
