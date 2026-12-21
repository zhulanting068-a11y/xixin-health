package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.common.Result;
import com.neusoft.xixin.model.ResultDetail;
import com.neusoft.xixin.service.DoctorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** 医生端（东软体检报告管理系统）：FR-16 ~ FR-28、BR-06、BR-08、BR-09。 */
@RestController
@RequestMapping("/api/doctor")
public class DoctorController extends BaseController {

    @Autowired private DoctorService doctorService;

    @GetMapping("/pending-appointments")
    public Result<List<Map<String, Object>>> pendingAppointments(HttpServletRequest req) {
        doctor(req);
        return Result.success(doctorService.pendingAppointments());
    }

    @PostMapping("/check-in")
    public Result<Map<String, Object>> checkIn(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Integer appointmentId = integer(body, "appointmentId");
        if (appointmentId == null) throw new BizException("请提供预约单号 appointmentId");
        return Result.success(Collections.<String, Object>singletonMap(
                "record", doctorService.checkIn(appointmentId, doctor(req))));
    }

    @GetMapping("/records")
    public Result<List<Map<String, Object>>> records(HttpServletRequest req,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        doctor(req);
        return Result.success(doctorService.listRecords(keyword, status));
    }

    @GetMapping("/records/{recordId}")
    public Result<Map<String, Object>> recordDetail(HttpServletRequest req, @PathVariable String recordId) {
        doctor(req);
        return Result.success(doctorService.recordDetail(recordId));
    }

    @PostMapping("/results")
    public Result<ResultDetail> saveResult(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Integer itemId = integer(body, "itemId");
        if (itemId == null) throw new BizException("请提供项目编号 itemId");
        return Result.success(doctorService.saveResult(str(body, "recordId"), itemId,
                str(body, "value"), doctor(req)));
    }

    @PostMapping("/dept-summary")
    public Result<Map<String, Object>> deptSummary(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        doctor(req);
        String s = doctorService.deptSummary(str(body, "recordId"), str(body, "dept"), str(body, "custom"));
        return Result.success(Collections.<String, Object>singletonMap("summary", s));
    }

    @GetMapping("/summary/{recordId}")
    public Result<Map<String, Object>> summaryView(HttpServletRequest req, @PathVariable String recordId) {
        doctor(req);
        return Result.success(doctorService.summaryView(recordId));
    }

    @PostMapping("/conclusion")
    public Result<Map<String, Object>> saveConclusion(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        return Result.success(doctorService.saveConclusion(str(body, "recordId"),
                str(body, "summary"), str(body, "conclusion"), str(body, "advice"), doctor(req)));
    }

    @PostMapping("/audit")
    public Result<Map<String, Object>> audit(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Integer level = integer(body, "level");
        if (level == null) level = 1;
        return Result.success(doctorService.audit(str(body, "recordId"), level,
                bool(body, "pass", true), str(body, "opinion"), doctor(req)));
    }

    @PostMapping("/publish")
    public Result<Map<String, Object>> publish(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        return Result.success(Collections.<String, Object>singletonMap(
                "report", doctorService.publish(str(body, "recordId"), doctor(req))));
    }

    @PostMapping("/reports/{reportId}/withdraw")
    public Result<Void> withdraw(HttpServletRequest req, @PathVariable int reportId,
            @RequestBody Map<String, Object> body) {
        doctorService.withdraw(reportId, str(body, "reason"), doctor(req));
        return Result.success();
    }

    @PostMapping("/reports/{reportId}/print")
    public Result<Map<String, Object>> print(HttpServletRequest req, @PathVariable int reportId) {
        return Result.success(Collections.<String, Object>singletonMap(
                "printCount", doctorService.print(reportId, doctor(req))));
    }

    @GetMapping("/critical-alerts")
    public Result<List<Map<String, Object>>> criticalAlerts(HttpServletRequest req) {
        doctor(req);
        return Result.success(doctorService.criticalAlerts());
    }

    @GetMapping("/reports/{reportId}/text")
    public Result<Map<String, Object>> reportText(HttpServletRequest req, @PathVariable int reportId) {
        doctor(req);
        return Result.success(Collections.<String, Object>singletonMap(
                "text", doctorService.reportText(reportId, 0)));
    }
}
