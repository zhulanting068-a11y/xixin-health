package com.neusoft.xixin.service;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.model.*;
import com.neusoft.xixin.model.Package;
import com.neusoft.xixin.repository.DataStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** 医生端（东软体检报告管理系统）业务：到检登记 → 分科录入 → 总检审核 → 报告发布。 */
@Service
public class DoctorService {

    @Autowired private DataStore store;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static String now() { return LocalDateTime.now().format(DT); }

    private List<Integer> expectedItems(ExamRecord rec) {
        Appointment a = store.findAppointmentById(rec.getAppointmentId());
        List<Integer> ids = new ArrayList<Integer>();
        if (a != null) {
            Package p = store.findPackageById(a.getPackageId());
            if (p != null) ids.addAll(p.getItemIds());
            if (a.getExtraItemIds() != null) ids.addAll(a.getExtraItemIds());
        }
        // 历史演示记录
        if (ids.isEmpty()) for (int i = 1; i <= 12; i++) ids.add(i);
        return new ArrayList<Integer>(new LinkedHashSet<Integer>(ids));
    }

    // ---------------- 到检登记（FR-17） ----------------

    /** 登记护士的待检预约清单（FR-17 核对预约信息）。 */
    public List<Map<String, Object>> pendingAppointments() {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        Set<Integer> checkedIn = new HashSet<Integer>();
        for (ExamRecord r : store.listRecords()) checkedIn.add(r.getAppointmentId());
        for (Appointment a : store.listAppointments()) {
            if (!"待体检".equals(a.getStatus()) || checkedIn.contains(a.getId())) continue;
            Patient p = store.findPatientById(a.getPatientId());
            Package pkg = store.findPackageById(a.getPackageId());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", a.getId()); m.put("patientId", a.getPatientId());
            m.put("patientName", p == null ? "" : p.getName());
            m.put("packageName", pkg == null ? "" : pkg.getName());
            m.put("examDate", a.getExamDate()); m.put("timeSlot", a.getTimeSlot());
            m.put("status", a.getStatus());
            out.add(m);
        }
        return out;
    }

    public ExamRecord checkIn(int appointmentId, Doctor doctor) {
        Appointment a = store.findAppointmentById(appointmentId);
        if (a == null) throw new BizException(404, "预约单不存在，请核对预约单号");
        if (!"待体检".equals(a.getStatus())) throw new BizException("该预约单当前状态为「" + a.getStatus() + "」，不可登记");
        for (ExamRecord r : store.listRecords()) {
            if (r.getAppointmentId() == appointmentId) throw new BizException("该预约单已完成到检登记");
        }
        ExamRecord rec = new ExamRecord();
        rec.setId(String.format("TJ%s%03d", LocalDate.now().toString().replace("-", ""), store.nextRecordSeq()));
        rec.setAppointmentId(appointmentId); rec.setPatientId(a.getPatientId());
        rec.setExamDate(a.getExamDate()); rec.setStatus("在检"); rec.setCreatedAt(now());
        Map<String, Integer> prog = new LinkedHashMap<String, Integer>();
        for (String d : DataStore.depts()) prog.put(d, 0);
        rec.setDeptProgress(prog);
        store.addRecord(rec);
        a.setStatus("已完成");
        store.log(doctor.getName(), "到检登记", rec.getId(), "预约单 " + appointmentId + " 生成体检号");
        return rec;
    }

    // ---------------- 待检与进度（FR-18） ----------------

    public List<Map<String, Object>> listRecords(String keyword, String status) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (ExamRecord r : store.listRecords()) {
            if (status != null && status.length() > 0 && !status.equals(r.getStatus())) continue;
            Patient p = store.findPatientById(r.getPatientId());
            String name = p == null ? "" : p.getName();
            if (keyword != null && keyword.length() > 0
                    && !r.getId().contains(keyword) && !name.contains(keyword)
                    && !r.getExamDate().contains(keyword)) continue;
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", r.getId()); m.put("appointmentId", r.getAppointmentId());
            m.put("patientId", r.getPatientId()); m.put("patientName", name);
            m.put("examDate", r.getExamDate()); m.put("status", r.getStatus());
            m.put("deptProgress", r.getDeptProgress());
            m.put("resultCount", countResults(r.getId()));
            m.put("expectedCount", expectedItems(r).size());
            out.add(m);
        }
        Collections.reverse(out);
        return out;
    }

    private int countResults(String recordId) {
        int n = 0;
        for (ResultDetail d : store.listResults()) if (d.getRecordId().equals(recordId)) n++;
        return n;
    }

    public Map<String, Object> recordDetail(String recordId) {
        ExamRecord r = store.findRecordById(recordId);
        if (r == null) throw new BizException(404, "体检记录不存在");
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", r.getId()); m.put("patientId", r.getPatientId());
        m.put("examDate", r.getExamDate()); m.put("status", r.getStatus());
        Map<Integer, ResultDetail> filled = new HashMap<Integer, ResultDetail>();
        for (ResultDetail d : store.listResults()) {
            if (d.getRecordId().equals(recordId)) filled.put(d.getItemId(), d);
        }
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (Integer iid : expectedItems(r)) {
            CheckItem it = store.findItemById(iid);
            ResultDetail d = filled.get(iid);
            Map<String, Object> x = new LinkedHashMap<String, Object>();
            x.put("itemId", iid); x.put("name", it == null ? "" : it.getName());
            x.put("dept", it == null ? "" : it.getDept()); x.put("type", it == null ? "" : it.getType());
            x.put("unit", it == null ? "" : it.getUnit()); x.put("refRange", it == null ? "" : it.getRefRange());
            x.put("value", d == null ? "" : d.getValue());
            x.put("flag", d == null ? "未录入" : d.getFlag());
            x.put("deptSummary", d == null ? "" : d.getDeptSummary());
            list.add(x);
        }
        m.put("items", list);
        m.put("filled", filled.size()); m.put("total", list.size());
        return m;
    }

    // ---------------- 分科结果录入（FR-19 / BR-09 / FR-28） ----------------

    public ResultDetail saveResult(String recordId, int itemId, String value, Doctor doctor) {
        ExamRecord rec = store.findRecordById(recordId);
        if (rec == null) throw new BizException(404, "体检记录不存在");
        if ("已发布".equals(rec.getStatus())) throw new BizException("报告已发布，须先撤销后修订（BR-08）");
        CheckItem it = store.findItemById(itemId);
        if (it == null) throw new BizException(404, "检查项目不存在");
        if (value == null || value.trim().length() == 0) throw new BizException("结果值不能为空");
        // 分科医生只能录入本科室项目（需求 5.4 权限）
        if ("分科医生".equals(doctor.getRole()) && !doctor.getDept().equals(it.getDept())) {
            throw new BizException(403, "只能录入本科室（" + doctor.getDept() + "）的检查结果");
        }
        String flag = judge(it, value);
        ResultDetail d = new ResultDetail();
        d.setRecordId(recordId); d.setItemId(itemId); d.setValue(value.trim());
        d.setFlag(flag); d.setDoctorId(doctor.getId()); d.setCheckedAt(now());
        store.addResult(d);
        // 更新科室进度
        Map<String, Integer> prog = rec.getDeptProgress();
        if (prog != null && prog.containsKey(it.getDept())) {
            int c = 0;
            for (ResultDetail x : store.listResults()) {
                if (x.getRecordId().equals(recordId)) {
                    CheckItem xi = store.findItemById(x.getItemId());
                    if (xi != null && it.getDept().equals(xi.getDept())) c++;
                }
            }
            prog.put(it.getDept(), c);
        }
        if (countResults(recordId) >= expectedItems(rec).size() && "在检".equals(rec.getStatus())) {
            rec.setStatus("待总检");
        }
        store.log(doctor.getName(), "录入结果", recordId, it.getName() + "=" + value + "（" + flag + "）");
        if ("危急".equals(flag)) {
            store.log("系统", "危急值提醒", recordId, it.getName() + " 命中危急值规则，已置顶待处理");
        }
        return d;
    }

    /** BR-09：数值型与参考范围比较，命中危急值规则标「危急」并触发提醒。 */
    private String judge(CheckItem it, String value) {
        if (!"数值".equals(it.getType())) {
            return "正常";
        }
        double v;
        try { v = Double.parseDouble(value.trim()); }
        catch (NumberFormatException e) { throw new BizException("数值型项目请填写数字结果"); }
        for (CriticalRule c : store.listCriticalRules()) {
            if (c.getItemName().equals(it.getName()) && (v < c.getLow() || v > c.getHigh())) return "危急";
        }
        if (it.getRefLow() != null && v < it.getRefLow()) return "偏低";
        if (it.getRefHigh() != null && v > it.getRefHigh()) return "偏高";
        return "正常";
    }

    /** FR-20 科室小结生成：依据本科室结果自动生成，允许医生修改。 */
    public String deptSummary(String recordId, String dept, String custom) {
        ExamRecord rec = store.findRecordById(recordId);
        if (rec == null) throw new BizException(404, "体检记录不存在");
        if (custom != null && custom.trim().length() > 0) {
            for (ResultDetail d : store.listResults()) {
                if (d.getRecordId().equals(recordId)) {
                    CheckItem it = store.findItemById(d.getItemId());
                    if (it != null && dept.equals(it.getDept())) d.setDeptSummary(custom.trim());
                }
            }
            return custom.trim();
        }
        int abnormal = 0, critical = 0, n = 0;
        for (ResultDetail d : store.listResults()) {
            if (!d.getRecordId().equals(recordId)) continue;
            CheckItem it = store.findItemById(d.getItemId());
            if (it == null || !dept.equals(it.getDept())) continue;
            n++;
            if ("危急".equals(d.getFlag())) critical++;
            else if (!"正常".equals(d.getFlag())) abnormal++;
        }
        String s = dept + "共完成 " + n + " 项检查";
        if (critical > 0) s += "，其中 " + critical + " 项命中危急值，需总检重点关注";
        else if (abnormal > 0) s += "，其中 " + abnormal + " 项结果异常，建议结合临床复查";
        else s += "，未见明显异常";
        for (ResultDetail d : store.listResults()) {
            if (d.getRecordId().equals(recordId)) {
                CheckItem it = store.findItemById(d.getItemId());
                if (it != null && dept.equals(it.getDept())) d.setDeptSummary(s);
            }
        }
        return s;
    }

    // ---------------- 总检（FR-22 ~ FR-25） ----------------

    /** FR-22 总检汇总：异常项按危急、重大阳性、一般异常排序展示。 */
    public Map<String, Object> summaryView(String recordId) {
        ExamRecord rec = store.findRecordById(recordId);
        if (rec == null) throw new BizException(404, "体检记录不存在");
        List<Map<String, Object>> abnormal = new ArrayList<Map<String, Object>>();
        int filled = 0, total = expectedItems(rec).size();
        Map<String, String> summaries = new LinkedHashMap<String, String>();
        for (ResultDetail d : store.listResults()) {
            if (!d.getRecordId().equals(recordId)) continue;
            filled++;
            CheckItem it = store.findItemById(d.getItemId());
            if (it == null) continue;
            if (d.getDeptSummary() != null && d.getDeptSummary().length() > 0) {
                summaries.put(it.getDept(), d.getDeptSummary());
            }
            if (!"正常".equals(d.getFlag())) {
                Map<String, Object> x = new LinkedHashMap<String, Object>();
                x.put("name", it.getName()); x.put("dept", it.getDept());
                x.put("value", d.getValue()); x.put("unit", it.getUnit());
                x.put("flag", d.getFlag());
                x.put("rank", "危急".equals(d.getFlag()) ? 0 : ("偏高".equals(d.getFlag()) || "偏低".equals(d.getFlag())) ? 1 : 2);
                abnormal.add(x);
            }
        }
        Collections.sort(abnormal, new Comparator<Map<String, Object>>() {
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return ((Integer) a.get("rank")).compareTo((Integer) b.get("rank"));
            }
        });
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("recordId", recordId); m.put("filled", filled); m.put("total", total);
        m.put("deptSummaries", summaries); m.put("abnormal", abnormal);
        m.put("missing", Math.max(0, total - filled));
        return m;
    }

    /** FR-23 总检结论与建议：依据知识库自动生成，总检医生可编辑。 */
    public Map<String, Object> saveConclusion(String recordId, String summary, String conclusion, String advice, Doctor doctor) {
        ExamRecord rec = store.findRecordById(recordId);
        if (rec == null) throw new BizException(404, "体检记录不存在");
        if (!"总检医生".equals(doctor.getRole()) && !"系统管理员".equals(doctor.getRole())) {
            throw new BizException(403, "仅总检医生可出具总检结论");
        }
        Map<String, Object> view = summaryView(recordId);
        String s = summary == null || summary.length() == 0 ? autoSummary(view) : summary;
        String c = conclusion == null || conclusion.length() == 0 ? autoConclusion(view) : conclusion;
        String a = advice == null || advice.length() == 0 ? "1. 保持规律作息与均衡饮食；\n2. 每年定期体检；\n3. 异常指标按医嘱复查。" : advice;
        Report r = findReportByRecord(recordId);
        if (r == null) { r = new Report(); r.setRecordId(recordId); r.setPatientId(rec.getPatientId()); r.setVersion(1); store.addReport(r); }
        r.setSummary(s); r.setConclusion(c); r.setAdvice(a);
        r.setStatus("待审核"); r.setAuditDoctorId(null); r.setAuditTime(null);
        rec.setStatus("待审核");
        store.log(doctor.getName(), "总检结论", recordId, "生成综述、结论与建议");
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("reportId", r.getId()); m.put("summary", s); m.put("conclusion", c); m.put("advice", a);
        return m;
    }

    private String autoSummary(Map<String, Object> view) {
        StringBuilder sb = new StringBuilder("各科室检查已完成，");
        sb.append("共 ").append(view.get("filled")).append("/").append(view.get("total")).append(" 项有结果。");
        List<Map<String, Object>> ab = (List<Map<String, Object>>) view.get("abnormal");
        if (ab.isEmpty()) sb.append("各项指标基本正常，未见重大异常。");
        else sb.append("发现 ").append(ab.size()).append(" 项异常，其中危急项 ")
                .append(countFlag(ab, "危急")).append(" 项，详见异常清单。");
        return sb.toString();
    }

    private String autoConclusion(Map<String, Object> view) {
        List<Map<String, Object>> ab = (List<Map<String, Object>>) view.get("abnormal");
        if (countFlag(ab, "危急") > 0) return "存在危急值指标，建议尽快临床复核与干预，并列入重点随访。";
        if (ab.isEmpty()) return "本次体检未见重大异常，建议保持健康生活方式并定期复查。";
        return "部分指标偏离参考范围，建议结合临床复查，注意饮食、运动与作息。";
    }

    private int countFlag(List<Map<String, Object>> ab, String f) {
        int n = 0;
        for (Map<String, Object> x : ab) if (f.equals(x.get("flag"))) n++;
        return n;
    }

    /** FR-24 总检审核：初审与终审两级，不通过退回科室修改并留痕。 */
    public Map<String, Object> audit(String recordId, int level, boolean pass, String opinion, Doctor doctor) {
        ExamRecord rec = store.findRecordById(recordId);
        if (rec == null) throw new BizException(404, "体检记录不存在");
        if (!"总检医生".equals(doctor.getRole()) && !"系统管理员".equals(doctor.getRole())) {
            throw new BizException(403, "仅总检医生可执行审核");
        }
        Report r = findReportByRecord(recordId);
        if (r == null) throw new BizException("请先保存总检结论再提交审核");
        if (!pass) {
            rec.setStatus("在检"); r.setStatus("草稿");
            store.log(doctor.getName(), "审核退回", recordId, "第" + level + "级审核不通过：" + (opinion == null ? "" : opinion));
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("status", "退回科室修改"); m.put("opinion", opinion);
            return m;
        }
        if (level == 1) {
            rec.setStatus("待终审"); r.setStatus("初审通过");
        } else {
            rec.setStatus("待发布"); r.setStatus("终审通过");
            r.setAuditDoctorId(doctor.getId()); r.setAuditTime(now());
        }
        store.log(doctor.getName(), "总检审核", recordId, "第" + level + "级审核通过");
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("recordStatus", rec.getStatus()); m.put("reportStatus", r.getStatus());
        return m;
    }

    /** FR-25 / BR-06：全部项目有结果且终审通过方可发布。 */
    public Report publish(String recordId, Doctor doctor) {
        ExamRecord rec = store.findRecordById(recordId);
        if (rec == null) throw new BizException(404, "体检记录不存在");
        Map<String, Object> view = summaryView(recordId);
        int missing = (Integer) view.get("missing");
        if (missing > 0) throw new BizException("还有 " + missing + " 项未录入结果，禁止发布（BR-06）");
        Report r = findReportByRecord(recordId);
        if (r == null) throw new BizException("请先完成总检结论与审核");
        if (!"终审通过".equals(r.getStatus()) && !"已发布".equals(r.getStatus())) {
            throw new BizException("报告尚未通过初审与终审，禁止发布（BR-06）");
        }
        if ("已发布".equals(r.getStatus())) throw new BizException("报告已发布");
        r.setStatus("已发布"); r.setPublishTime(now());
        rec.setStatus("已发布");
        store.log(doctor.getName(), "报告发布", String.valueOf(r.getId()), "报告对患者端可见");
        return r;
    }

    /** FR-27 / BR-08：撤销后回到审核前状态，重新审核生成新版本。 */
    public void withdraw(int reportId, String reason, Doctor doctor) {
        Report r = store.findReportById(reportId);
        if (r == null) throw new BizException(404, "报告不存在");
        if (!"已发布".equals(r.getStatus())) throw new BizException("仅已发布报告可撤销");
        if (reason == null || reason.trim().length() == 0) throw new BizException("请填写撤销原因");
        r.setVersion(r.getVersion() + 1);
        r.setStatus("草稿"); r.setPublishTime(null); r.setAuditDoctorId(null); r.setAuditTime(null);
        ExamRecord rec = store.findRecordById(r.getRecordId());
        if (rec != null) rec.setStatus("在检");
        store.log(doctor.getName(), "撤销报告", String.valueOf(reportId),
                "版本升至 v" + r.getVersion() + "，原因：" + reason);
    }

    /** FR-26 报告打印与补打：记录打印次数与操作人。 */
    public int print(int reportId, Doctor doctor) {
        Report r = store.findReportById(reportId);
        if (r == null) throw new BizException(404, "报告不存在");
        r.setPrintCount(r.getPrintCount() + 1);
        store.log(doctor.getName(), "打印报告", String.valueOf(reportId), "第 " + r.getPrintCount() + " 次打印");
        return r.getPrintCount();
    }

    /** FR-28 危急值与重大阳性提醒：待处理列表置顶。 */
    public List<Map<String, Object>> criticalAlerts() {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (ResultDetail d : store.listResults()) {
            if (!"危急".equals(d.getFlag()) && !"偏高".equals(d.getFlag()) && !"偏低".equals(d.getFlag())) continue;
            CheckItem it = store.findItemById(d.getItemId());
            ExamRecord rec = store.findRecordById(d.getRecordId());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("recordId", d.getRecordId()); m.put("itemName", it == null ? "" : it.getName());
            m.put("value", d.getValue()); m.put("unit", it == null ? "" : it.getUnit());
            m.put("flag", d.getFlag()); m.put("checkedAt", d.getCheckedAt());
            m.put("status", rec == null ? "" : rec.getStatus());
            out.add(m);
        }
        Collections.sort(out, new Comparator<Map<String, Object>>() {
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return ("危急".equals(b.get("flag")) ? 1 : 0) - ("危急".equals(a.get("flag")) ? 1 : 0);
            }
        });
        return out;
    }

    private Report findReportByRecord(String recordId) {
        for (Report r : store.listReports()) if (r.getRecordId().equals(recordId)) return r;
        return null;
    }

    /** 供患者端 PDF 下载使用的报告文本（FR-14）。 */
    public String reportText(int reportId, int patientId) {
        Report r = store.findReportById(reportId);
        if (r == null) throw new BizException(404, "报告不存在");
        if (!"已发布".equals(r.getStatus())) throw new BizException(403, "报告未发布");
        Patient p = store.findPatientById(r.getPatientId());
        StringBuilder sb = new StringBuilder();
        sb.append("熙心健康体检报告\n");
        sb.append("报告编号：").append(r.getId()).append("  版本：v").append(r.getVersion()).append("\n");
        sb.append("体检号：").append(r.getRecordId()).append("\n");
        sb.append("体检人：").append(p == null ? "" : p.getName()).append("\n");
        sb.append("发布时间：").append(r.getPublishTime()).append("\n\n");
        sb.append("【总检综述】\n").append(r.getSummary()).append("\n\n");
        sb.append("【体检结论】\n").append(r.getConclusion()).append("\n\n");
        sb.append("【健康建议】\n").append(r.getAdvice()).append("\n\n");
        sb.append("【检查结果明细】\n");
        for (ResultDetail d : store.listResults()) {
            if (!d.getRecordId().equals(r.getRecordId())) continue;
            CheckItem it = store.findItemById(d.getItemId());
            if (it == null) continue;
            sb.append(it.getDept()).append(" | ").append(it.getName()).append(" | ")
              .append(d.getValue()).append(" ").append(it.getUnit()).append(" | 参考 ")
              .append(it.getRefRange()).append(" | ").append(d.getFlag()).append("\n");
        }
        return sb.toString();
    }
}
