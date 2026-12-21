package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.Result;
import com.neusoft.xixin.model.OperationLog;
import com.neusoft.xixin.model.Package; // 显式导入以覆盖 java.lang.Package
import com.neusoft.xixin.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** 管理端（zzj/123）：FR-29 统计、FR-30 基础数据、账号权限与操作日志。 */
@RestController
@RequestMapping("/api/admin")
public class AdminController extends BaseController {

    @Autowired private AdminService adminService;

    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics(HttpServletRequest req) {
        admin(req);
        return Result.success(adminService.statistics());
    }

    @GetMapping("/base-data")
    public Result<Map<String, Object>> baseData(HttpServletRequest req) {
        admin(req);
        return Result.success(adminService.baseData());
    }

    @PostMapping("/packages")
    public Result<Package> addPackage(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Double price = decimal(body, "price");
        return Result.success(adminService.addPackage(str(body, "name"), str(body, "type"),
                price == null ? 0 : price, str(body, "genderLimit"), admin(req)));
    }

    @GetMapping("/accounts")
    public Result<List<Map<String, Object>>> accounts(HttpServletRequest req) {
        admin(req);
        return Result.success(adminService.accounts());
    }

    @GetMapping("/logs")
    public Result<List<OperationLog>> logs(HttpServletRequest req) {
        admin(req);
        return Result.success(adminService.operationLogs());
    }
}
