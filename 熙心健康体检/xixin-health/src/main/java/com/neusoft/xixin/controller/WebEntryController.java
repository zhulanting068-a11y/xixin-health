package com.neusoft.xixin.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Vue 医生工作台（东软体检报告管理系统）入口跳转。
 * 构建产物放在 classpath:/static/web/，Spring Boot 不会自动为子目录提供 index.html，
 * 因此访问 /web 或 /web/ 时重定向到 /web/index.html（Vue 使用 hash 路由，无需服务端 history 回退）。
 */
@Controller
public class WebEntryController {

    @GetMapping({"/web", "/web/"})
    public String webEntry() {
        return "redirect:/web/index.html";
    }
}
