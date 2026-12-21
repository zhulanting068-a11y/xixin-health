package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.Result;
import com.neusoft.xixin.repository.DataStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** FR-33 健康检查：返回服务状态与数据层连通性。 */
@RestController
public class HealthController {

    @Autowired private DataStore store;

    @GetMapping({"/api/health", "/health"})
    public Result<Map<String, Object>> health() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("status", "UP");
        m.put("service", "xixin-health");
        m.put("version", "1.0.0");
        m.put("database", "UP (DataStore 内存演示仓储；生产 MySQL 8.0 脚本见 sql/)");
        m.put("packages", store.listPackages().size());
        m.put("items", store.listItems().size());
        m.put("patients", store.listPatients().size());
        m.put("doctors", store.listDoctors().size());
        m.put("serverTime", java.time.LocalDateTime.now().toString());
        return Result.success(m);
    }
}
