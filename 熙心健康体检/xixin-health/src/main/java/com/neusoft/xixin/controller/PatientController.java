package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.common.Result;
import com.neusoft.xixin.model.Patient;
import com.neusoft.xixin.repository.DataStore;
import com.neusoft.xixin.service.DoctorService;
import com.neusoft.xixin.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** 患者端（微信小程序 / HTML5）业务接口：FR-02 ~ FR-14、BR-01 ~ BR-05、BR-07、BR-10。 */
@RestController
@RequestMapping("/api/patient")
public class PatientController extends BaseController {

    @Autowired private PatientService patientService;
    @Autowired private DoctorService doctorService;
    @Autowired private DataStore store;

    /** 仅允许本人或已授权家庭成员（BR-07），用于家属代约与代查报告。 */
    private int allowedPatient(int me, Integer requested) {
        if (requested == null || requested == me) return me;
        Patient p = store.findPatientById(requested);
        if (p == null || p.getMemberOf() == null || p.getMemberOf() != me) {
            throw new BizException(403, "仅可操作本人或已授权家庭成员的数据");
        }
        return requested;
    }

    // ---------------- 套餐（FR-04 / FR-05 / BR-03 / BR-04） ----------------

    @GetMapping("/packages")
    public Result<List<Map<String, Object>>> packages(
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) Integer age,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) String type) {
        return Result.success(patientService.listPackages(gender, age, maxPrice, type));
    }

    @GetMapping("/packages/{id}")
    public Result<Map<String, Object>> packageDetail(@PathVariable int id) {
        return Result.success(patientService.packageDetail(id));
    }

    // ---------------- 号源（FR-06） ----------------

    @GetMapping("/slots")
    public Result<List<Map<String, Object>>> slots(@RequestParam(defaultValue = "14") int days) {
        return Result.success(patientService.listSlots(days));
    }

    @GetMapping("/calendar")
    public Result<List<Map<String, Object>>> calendar(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        java.time.LocalDate now = java.time.LocalDate.now();
        return Result.success(patientService.calendar(year == null ? now.getYear() : year,
                month == null ? now.getMonthValue() : month));
    }

    // ---------------- 预约（FR-07 ~ FR-10） ----------------

    @PostMapping("/appointments")
    public Result<Map<String, Object>> submit(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        int pid = allowedPatient(patient(req), integer(body, "patientId"));
        Integer packageId = integer(body, "packageId");
        if (packageId == null) throw new BizException("请选择体检套餐");
        return Result.success(java.util.Collections.<String, Object>singletonMap(
                "appointment", patientService.submit(pid, packageId, intList(body, "extraItemIds"),
                        str(body, "examDate"), str(body, "timeSlot"))));
    }

    @GetMapping("/appointments")
    public Result<List<Map<String, Object>>> appointments(HttpServletRequest req,
            @RequestParam(required = false) Integer patientId,
            @RequestParam(required = false) String status) {
        return Result.success(patientService.myAppointments(allowedPatient(patient(req), patientId), status));
    }

    @PostMapping("/appointments/{id}/cancel")
    public Result<Void> cancel(HttpServletRequest req, @PathVariable int id,
            @RequestBody(required = false) Map<String, Object> body) {
        patientService.cancel(patient(req), id);
        return Result.success();
    }

    @PostMapping("/appointments/{id}/reschedule")
    public Result<Map<String, Object>> reschedule(HttpServletRequest req, @PathVariable int id,
            @RequestBody Map<String, Object> body) {
        return Result.success(java.util.Collections.<String, Object>singletonMap(
                "appointment", patientService.reschedule(patient(req), id,
                        str(body, "examDate"), str(body, "timeSlot"))));
    }

    // ---------------- 实名建档与家庭成员（FR-02 / FR-03） ----------------

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile(HttpServletRequest req,
            @RequestParam(required = false) Integer patientId) {
        return Result.success(patientService.profile(allowedPatient(patient(req), patientId)));
    }

    @PostMapping("/profile")
    public Result<Void> saveProfile(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        patientService.saveProfile(patient(req), str(body, "name"), str(body, "idCard"), str(body, "phone"));
        return Result.success();
    }

    @GetMapping("/family")
    public Result<List<Map<String, Object>>> family(HttpServletRequest req) {
        return Result.success(patientService.familyMembers(patient(req)));
    }

    // ---------------- 报告（FR-11 ~ FR-14 / BR-07） ----------------

    @GetMapping("/reports")
    public Result<List<Map<String, Object>>> reports(HttpServletRequest req,
            @RequestParam(required = false) Integer patientId) {
        return Result.success(patientService.listReports(allowedPatient(patient(req), patientId)));
    }

    @GetMapping("/reports/{id}")
    public Result<Map<String, Object>> reportDetail(HttpServletRequest req, @PathVariable int id,
            @RequestParam(required = false) Integer patientId) {
        return Result.success(patientService.reportDetail(allowedPatient(patient(req), patientId), id));
    }

    @GetMapping("/compare")
    public Result<Map<String, Object>> compare(HttpServletRequest req,
            @RequestParam int itemId, @RequestParam(required = false) Integer patientId) {
        return Result.success(patientService.compare(allowedPatient(patient(req), patientId), itemId));
    }

    /** FR-14：导出报告文本，浏览器可另存或打印为 PDF。 */
    @GetMapping("/reports/{id}/download")
    public ResponseEntity<byte[]> download(HttpServletRequest req, @PathVariable int id,
            @RequestParam(required = false) Integer patientId) {
        int pid = allowedPatient(patient(req), patientId);
        // 先校验可见范围（BR-07）
        patientService.reportDetail(pid, id);
        String text = doctorService.reportText(id, pid);
        HttpHeaders h = new HttpHeaders();
        h.setContentType(new MediaType("text", "plain", StandardCharsets.UTF_8));
        h.setContentDispositionFormData("attachment", "xixin-report-" + id + ".txt");
        return new ResponseEntity<byte[]>(text.getBytes(StandardCharsets.UTF_8), h, 200);
    }

    /** FR-14：可打印 HTML 报告页（浏览器“打印/另存为 PDF”即得 PDF 报告）。 */
    @GetMapping(value = "/reports/{id}/print", produces = "text/html;charset=UTF-8")
    public ResponseEntity<byte[]> printHtml(HttpServletRequest req, @PathVariable int id,
            @RequestParam(required = false) Integer patientId) {
        int pid = allowedPatient(patient(req), patientId);
        Map<String, Object> r = patientService.reportDetail(pid, id);
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang='zh-CN'><head><meta charset='UTF-8'><title>熙心健康体检报告 #")
          .append(id).append("</title><style>body{font-family:'Microsoft YaHei',sans-serif;margin:32px;color:#1f2937}")
          .append("h1{color:#0d9488;text-align:center}table{width:100%;border-collapse:collapse;margin-top:16px}")
          .append("td,th{border:1px solid #d1d5db;padding:6px 10px;font-size:13px}th{background:#f0fdfa}")
          .append(".ab{color:#dc2626;font-weight:bold}</style></head><body>")
          .append("<h1>熙心健康体检报告</h1><p>报告编号：").append(id).append("　版本：v").append(r.get("version"))
          .append("　发布时间：").append(r.get("publishTime")).append("</p>")
          .append("<h3>总检综述</h3><p>").append(r.get("summary")).append("</p>")
          .append("<h3>体检结论</h3><p>").append(r.get("conclusion")).append("</p>")
          .append("<h3>健康建议</h3><pre style='font-family:inherit'>").append(r.get("advice")).append("</pre>")
          .append("<h3>检查结果明细</h3><table><tr><th>科室</th><th>项目</th><th>结果</th><th>单位</th><th>参考范围</th><th>标识</th></tr>");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> details = (List<Map<String, Object>>) r.get("details");
        for (Map<String, Object> d : details) {
            sb.append("<tr><td>").append(d.get("dept")).append("</td><td>").append(d.get("name"))
              .append("</td><td>").append(d.get("value")).append("</td><td>").append(d.get("unit"))
              .append("</td><td>").append(d.get("refRange")).append("</td><td class='ab'>")
              .append(d.get("flag")).append("</td></tr>");
        }
        sb.append("</table></body></html>");
        HttpHeaders h = new HttpHeaders();
        h.setContentType(new MediaType("text", "html", StandardCharsets.UTF_8));
        return new ResponseEntity<byte[]>(sb.toString().getBytes(StandardCharsets.UTF_8), h, 200);
    }
}
