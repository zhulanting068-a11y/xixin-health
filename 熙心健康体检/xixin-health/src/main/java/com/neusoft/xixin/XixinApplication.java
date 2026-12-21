package com.neusoft.xixin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 熙心健康体检管理系统启动类。
 * 三端共用一套业务逻辑：患者端 /api/patient/**，医生端 /api/doctor/**，管理端 /api/admin/**。
 */
@SpringBootApplication
public class XixinApplication {
    public static void main(String[] args) {
        SpringApplication.run(XixinApplication.class, args);
    }
}
