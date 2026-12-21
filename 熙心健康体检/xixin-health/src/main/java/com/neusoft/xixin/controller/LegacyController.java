package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.Result;
import com.neusoft.xixin.model.Doctor;
import com.neusoft.xixin.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 课程接口兼容层：保留教材/语雀笔记中「用户端 15 接口 + 医生端 12 接口」的路径命名，
 * 全部转发到同一套 Service，保证新前端与课程旧前端均可对接。
 */
@RestController
public class LegacyController extends BaseController {

    @Autowired private AuthService authService;
    @Autowired private PatientService patientService;
    @Autowired private DoctorService doctorService;
    @Autowired private AdminService adminService;
    @Autowired private AiService aiService;

    // ================= 用户端 15 接口 =================

    @PostMapping("/user/login")
    public Result<Map<String, Object>> userLogin(@RequestBody Map<String, Object> body) {
        return Result.success(authService.patientLogin(str(body, "code"), integer(body, "patientId")));
    }

    @GetMapping("/user/info")
    public Result<Map<String, Object>> userInfo(HttpServletRequest req,
            @RequestParam(required = false) Integer patientId) {
        int pid = patient(req);
        if (patientId != null && patientId != pid) {
            for (Map<String, Object> f : patientService.familyMembers(pid)) {
                if (Integer.valueOf(String.valueOf(f.get("id"))) == patientId.intValue()) {
                    return Result.success(patientService.profile(patientId));
                }
            }
            throw new com.neusoft.xixin.common.BizException(403, "无权查看该用户档案");
        }
        return Result.success(patientService.profile(pid));
    }

    @PostMapping("/user/realname")
    public Result<Void> realname(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        patientService.saveProfile(patient(req), str(body, "name"), str(body, "idCard"), str(body, "phone"));
        return Result.success();
    }

    @GetMapping("/user/family")
    public Result<List<Map<String, Object>>> family(HttpServletRequest req) {
        return Result.success(patientService.familyMembers(patient(req)));
    }

    @GetMapping("/package/list")
    public Result<List<Map<String, Object>>> packageList(
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) Integer age,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) String type) {
        return Result.success(patientService.listPackages(gender, age, maxPrice, type));
    }

    @GetMapping("/package/detail/{id}")
    public Result<Map<String, Object>> packageDetail(@PathVariable int id) {
        return Result.success(patientService.packageDetail(id));
    }

    @GetMapping({"/appointment/calendar", "/appointment/listAppointmentCalendar"})
    public Result<List<Map<String, Object>>> calendar(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        LocalDate now = LocalDate.now();
        return Result.success(patientService.calendar(year == null ? now.getYear() : year,
                month == null ? now.getMonthValue() : month));
    }

    @GetMapping("/appointment/slots")
    public Result<List<Map<String, Object>>> slots(@RequestParam(defaultValue = "14") int days) {
        return Result.success(patientService.listSlots(days));
    }

    @PostMapping("/appointment/submit")
    public Result<Map<String, Object>> appointmentSubmit(HttpServletRequest req,
            @RequestBody Map<String, Object> body) {
        int pid = patient(req);
        Integer target = integer(body, "patientId");
        if (target != null && target != pid) {
            for (Map<String, Object> f : patientService.familyMembers(pid)) {
                if (Integer.valueOf(String.valueOf(f.get("id"))) == target.intValue()) { pid = target; break; }
            }
        }
        Integer packageId = integer(body, "packageId");
        return Result.success(Collections.<String, Object>singletonMap("appointment",
                patientService.submit(pid, packageId == null ? 1 : packageId,
                        intList(body, "extraItemIds"), str(body, "examDate"), str(body, "timeSlot"))));
    }

    @GetMapping("/appointment/list")
    public Result<List<Map<String, Object>>> appointmentList(HttpServletRequest req,
            @RequestParam(required = false) String status) {
        return Result.success(patientService.myAppointments(patient(req), status));
    }

    @PostMapping("/appointment/cancel")
    public Result<Void> appointmentCancel(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Integer id = integer(body, "appointmentId");
        patientService.cancel(patient(req), id == null ? 0 : id);
        return Result.success();
    }

    @PostMapping("/appointment/reschedule")
    public Result<Map<String, Object>> appointmentReschedule(HttpServletRequest req,
            @RequestBody Map<String, Object> body) {
        Integer id = integer(body, "appointmentId");
        return Result.success(Collections.<String, Object>singletonMap("appointment",
                patientService.reschedule(patient(req), id == null ? 0 : id,
                        str(body, "examDate"), str(body, "timeSlot"))));
    }

    @GetMapping("/report/list")
    public Result<List<Map<String, Object>>> reportList(HttpServletRequest req,
            @RequestParam(required = false) Integer patientId) {
        int pid = patient(req);
        if (patientId != null && patientId != pid) {
            for (Map<String, Object> f : patientService.familyMembers(pid)) {
                if (Integer.valueOf(String.valueOf(f.get("id"))) == patientId.intValue()) { pid = patientId; break; }
            }
        }
        return Result.success(patientService.listReports(pid));
    }

    @GetMapping("/report/detail/{id}")
    public Result<Map<String, Object>> reportDetail(HttpServletRequest req, @PathVariable int id,
            @RequestParam(required = false) Integer patientId) {
        int pid = patient(req);
        if (patientId != null && patientId != pid) {
            for (Map<String, Object> f : patientService.familyMembers(pid)) {
                if (Integer.valueOf(String.valueOf(f.get("id"))) == patientId.intValue()) { pid = patientId; break; }
            }
        }
        return Result.success(patientService.reportDetail(pid, id));
    }

    @PostMapping("/ai/chat")
    public Result<Map<String, Object>> aiChat(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        String role = str(body, "role");
        return Result.success(aiService.chat(str(body, "sessionId"),
                role == null ? "guide" : role, str(body, "message"), patient(req)));
    }

    // ================= 医生端 12 接口 =================

    @PostMapping("/doctor/login")
    public Result<Map<String, Object>> doctorLogin(@RequestBody Map<String, Object> body) {
        return Result.success(authService.doctorLogin(str(body, "username"), str(body, "password")));
    }

    @GetMapping("/doctor/pending")
    public Result<List<Map<String, Object>>> doctorPending(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return Result.success(doctorService.listRecords(keyword, status));
    }

    @PostMapping("/doctor/checkin")
    public Result<Map<String, Object>> checkin(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Integer id = integer(body, "appointmentId");
        return Result.success(Collections.<String, Object>singletonMap("record",
                doctorService.checkIn(id == null ? 0 : id, doctor(req))));
    }

    @GetMapping("/doctor/record/{recordId}")
    public Result<Map<String, Object>> doctorRecord(@PathVariable String recordId) {
        return Result.success(doctorService.recordDetail(recordId));
    }

    @PostMapping("/doctor/result/save")
    public Result<Map<String, Object>> resultSave(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Integer itemId = integer(body, "itemId");
        return Result.success(Collections.<String, Object>singletonMap("result",
                doctorService.saveResult(str(body, "recordId"), itemId == null ? 0 : itemId,
                        str(body, "value"), doctor(req))));
    }

    @PostMapping("/doctor/dept/summary")
    public Result<Map<String, Object>> deptSummary(@RequestBody Map<String, Object> body) {
        return Result.success(Collections.<String, Object>singletonMap("summary",
                doctorService.deptSummary(str(body, "recordId"), str(body, "dept"), str(body, "custom"))));
    }

    @GetMapping("/doctor/summary/{recordId}")
    public Result<Map<String, Object>> summary(@PathVariable String recordId) {
        return Result.success(doctorService.summaryView(recordId));
    }

    @PostMapping("/doctor/conclusion")
    public Result<Map<String, Object>> conclusion(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Doctor d = doctor(req);
        return Result.success(doctorService.saveConclusion(str(body, "recordId"),
                str(body, "summary"), str(body, "conclusion"), str(body, "advice"), d));
    }

    @PostMapping("/doctor/audit")
    public Result<Map<String, Object>> audit(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Integer level = integer(body, "level");
        return Result.success(doctorService.audit(str(body, "recordId"), level == null ? 1 : level,
                bool(body, "pass", true), str(body, "opinion"), doctor(req)));
    }

    @PostMapping("/doctor/publish")
    public Result<Map<String, Object>> publish(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        return Result.success(Collections.<String, Object>singletonMap("report",
                doctorService.publish(str(body, "recordId"), doctor(req))));
    }

    @PostMapping("/doctor/report/withdraw")
    public Result<Void> withdraw(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        Integer reportId = integer(body, "reportId");
        doctorService.withdraw(reportId == null ? 0 : reportId, str(body, "reason"), doctor(req));
        return Result.success();
    }

    @GetMapping("/doctor/critical/alerts")
    public Result<List<Map<String, Object>>> alerts() {
        return Result.success(doctorService.criticalAlerts());
    }

    // ================= 管理端兼容入口 =================

    @PostMapping("/admin/login")
    public Result<Map<String, Object>> adminLogin(@RequestBody Map<String, Object> body) {
        return Result.success(authService.adminLogin(str(body, "username"), str(body, "password")));
    }

    @GetMapping("/admin/statistics")
    public Result<Map<String, Object>> adminStatistics(HttpServletRequest req) {
        admin(req);
        return Result.success(adminService.statistics());
    }

    @GetMapping("/admin/baseData")
    public Result<Map<String, Object>> adminBaseData(HttpServletRequest req) {
        admin(req);
        return Result.success(adminService.baseData());
    }
}
