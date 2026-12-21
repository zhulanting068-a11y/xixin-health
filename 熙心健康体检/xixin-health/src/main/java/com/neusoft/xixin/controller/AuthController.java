package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.Result;
import com.neusoft.xixin.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/** 三端登录与会话：医生端、管理端、患者端令牌互不串用。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController extends BaseController {

    @Autowired private AuthService authService;

    @PostMapping("/doctor/login")
    public Result<Map<String, Object>> doctorLogin(@RequestBody Map<String, Object> body) {
        return Result.success(authService.doctorLogin(str(body, "username"), str(body, "password")));
    }

    @PostMapping("/admin/login")
    public Result<Map<String, Object>> adminLogin(@RequestBody Map<String, Object> body) {
        return Result.success(authService.adminLogin(str(body, "username"), str(body, "password")));
    }

    /** FR-01：模拟 wx.login -> code -> openid -> 查/建用户；支持直接指定演示 patientId。 */
    @PostMapping("/patient/login")
    public Result<Map<String, Object>> patientLogin(@RequestBody Map<String, Object> body) {
        return Result.success(authService.patientLogin(str(body, "code"), integer(body, "patientId")));
    }

    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest req) {
        return Result.success(authService.me(token(req)));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest req) {
        authService.logout(token(req));
        return Result.success();
    }
}
