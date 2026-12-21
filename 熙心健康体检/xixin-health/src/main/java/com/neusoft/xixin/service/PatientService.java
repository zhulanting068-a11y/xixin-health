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

/** 患者端业务：套餐、号源、预约全流程与报告查询，集中保证 BR-01 ~ BR-05、BR-07、BR-10。 */
@Service
public class PatientService {

    @Autowired private DataStore store;
    @Autowired private PaymentService paymentService;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ---------------- 套餐 ----------------

    public List<Map<String, Object>> listPackages(String gender, Integer age, Double maxPrice, String type) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Package p : store.listPackages()) {
            if (gender != null && !"不限".equals(p.getGenderLimit()) && !gender.equals(p.getGenderLimit())) continue;
            if (age != null && (age < p.getAgeMin() || age > p.getAgeMax())) continue;
            if (maxPrice != null && p.getPrice() > maxPrice) continue;
            if (type != null && type.length() > 0 && !type.equals(p.getType())) continue;
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", p.getId()); m.put("name", p.getName()); m.put("type", p.getType());
            m.put("genderLimit", p.getGenderLimit());
            m.put("ageRange", p.getAgeMin() + "-" + p.getAgeMax());
            m.put("price", p.getPrice()); m.put("itemCount", p.getItemIds().size());
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> packageDetail(int id) {
        Package p = store.findPackageById(id);
        if (p == null) throw new BizException(404, "套餐不存在");
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", p.getId()); m.put("name", p.getName()); m.put("price", p.getPrice());
        m.put("genderLimit", p.getGenderLimit()); m.put("type", p.getType());
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (Integer iid : p.getItemIds()) {
            CheckItem it = store.findItemById(iid);
            if (it != null) list.add(itemMap(it));
        }
        m.put("items", list);
        List<Map<String, Object>> extra = new ArrayList<Map<String, Object>>();
        for (CheckItem it : store.listItems()) {
            if (!p.getItemIds().contains(it.getId()) && extra.size() < 8) extra.add(itemMap(it));
        }
        m.put("extraItems", extra);
        return m;
    }

    private Map<String, Object> itemMap(CheckItem it) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", it.getId()); m.put("code", it.getCode()); m.put("name", it.getName());
        m.put("dept", it.getDept()); m.put("type", it.getType()); m.put("unit", it.getUnit());
        m.put("refRange", it.getRefRange()); m.put("price", it.getPrice());
        m.put("genderLimit", it.getGenderLimit()); m.put("excludeGroup", it.getExcludeGroup());
        return m;
    }

    // ---------------- 号源 ----------------

    /** FR-06：未来 14 天各日期的可预约时段与剩余名额。 */
    public List<Map<String, Object>> listSlots(int days) {
        if (days <= 0 || days > 30) days = 14;
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<String, List<Map<String, Object>>>();
        for (TimeSlot s : store.listSlots()) {
            if (!grouped.containsKey(s.getDate())) grouped.put(s.getDate(), new ArrayList<Map<String, Object>>());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("time", s.getTime());
            m.put("capacity", s.getCapacity());
            m.put("remain", Math.max(0, s.getCapacity() - s.getUsed()));
            m.put("available", s.getUsed() < s.getCapacity());
            grouped.get(s.getDate()).add(m);
        }
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Map.Entry<String, List<Map<String, Object>>> e : grouped.entrySet()) {
            Map<String, Object> d = new LinkedHashMap<String, Object>();
            d.put("date", e.getKey()); d.put("slots", e.getValue());
            out.add(d);
        }
        return out;
    }

    /** 兼容课程 calendar/listAppointmentCalendar 接口：按年月生成预约日历。 */
    public List<Map<String, Object>> calendar(int year, int month) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (TimeSlot s : store.listSlots()) {
            LocalDate d = LocalDate.parse(s.getDate());
            if (d.getYear() == year && d.getMonthValue() == month) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("date", s.getDate()); m.put("time", s.getTime());
                m.put("remain", s.getCapacity() - s.getUsed());
                m.put("capacity", s.getCapacity());
                out.add(m);
            }
        }
        return out;
    }

    // ---------------- 预约 ----------------

    /** FR-07 / BR-01 ~ BR-04：提交预约并原子占用名额。 */
    public Appointment submit(int patientId, int packageId, List<Integer> extraItemIds,
                              String examDate, String timeSlot) {
        Patient patient = store.findPatientById(patientId);
        if (patient == null) throw new BizException(404, "患者档案不存在，请先实名建档");
        Package pkg = store.findPackageById(packageId);
        if (pkg == null) throw new BizException(404, "套餐不存在");
        if (extraItemIds == null) extraItemIds = new ArrayList<Integer>();

        // BR-02 实名校验
        if (patient.getIdCard() == null || patient.getIdCard().length() != 18) {
            throw new BizException("请先完成实名建档后再提交预约");
        }
        // BR-03 套餐适配（性别 / 年龄）
        if (!"不限".equals(pkg.getGenderLimit()) && !pkg.getGenderLimit().equals(patient.getGender())) {
            throw new BizException("该套餐仅限" + pkg.getGenderLimit() + "性，当前档案不符合，请更换套餐");
        }
        int age = calcAge(patient.getBirthDate());
        if (age < pkg.getAgeMin() || age > pkg.getAgeMax()) {
            throw new BizException("年龄不在套餐适用范围（" + pkg.getAgeMin() + "-" + pkg.getAgeMax() + "岁）");
        }
        // BR-04 项目互斥（套餐项目 + 加项）
        Set<String> groups = new HashSet<String>();
        List<Integer> all = new ArrayList<Integer>(pkg.getItemIds());
        for (Integer id : extraItemIds) {
            CheckItem it = store.findItemById(id);
            if (it == null) throw new BizException("加项 " + id + " 不存在");
            if (!"不限".equals(it.getGenderLimit()) && !it.getGenderLimit().equals(patient.getGender())) {
                throw new BizException("加项「" + it.getName() + "」仅限" + it.getGenderLimit() + "性，不可选择");
            }
            all.add(id);
        }
        for (Integer id : all) {
            CheckItem it = store.findItemById(id);
            if (it != null && it.getExcludeGroup() != null) {
                if (!groups.add(it.getExcludeGroup())) {
                    throw new BizException("存在互斥检查项（" + it.getExcludeGroup() + "），请去掉其中一项后再提交");
                }
            }
        }
        // BR-02 同一患者同一体检日期只能有一个有效预约
        for (Appointment a : store.listAppointments()) {
            if (a.getPatientId() == patientId && a.getExamDate().equals(examDate) && "待体检".equals(a.getStatus())) {
                throw new BizException("当日已有预约，不能重复提交");
            }
        }
        // BR-01 提交时再次校验并原子预扣
        if (!store.occupySlot(examDate, timeSlot)) {
            throw new BizException("该时段已约满，请选择其他日期或时段");
        }
        double price = pkg.getPrice();
        for (Integer id : extraItemIds) {
            CheckItem it = store.findItemById(id);
            if (it != null) price += it.getPrice();
        }
        Appointment a = new Appointment();
        a.setPatientId(patientId); a.setPackageId(packageId);
        a.setExtraItemIds(new ArrayList<Integer>(extraItemIds));
        a.setExamDate(examDate); a.setTimeSlot(timeSlot); a.setStatus("待体检");
        a.setCreatedAt(LocalDateTime.now().format(DT)); a.setRescheduleCount(0);
        a.setTotalPrice(price);
        store.addAppointment(a);
        store.log(patient.getName(), "提交预约", "预约单" + a.getId(),
                pkg.getName() + " " + examDate + " " + timeSlot);
        // 预约支付闭环：提交预约自动生成待支付单（缴费在到检前完成）
        paymentService.createForAppointment(a.getId(), null);
        return a;
    }

    private int calcAge(String birth) {
        if (birth == null || birth.length() < 4) return 30;
        try { return LocalDate.now().getYear() - Integer.parseInt(birth.substring(0, 4)); }
        catch (Exception e) { return 30; }
    }

    public List<Map<String, Object>> myAppointments(int patientId, String status) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Appointment a : store.listAppointments()) {
            if (a.getPatientId() != patientId) continue;
            if (status != null && status.length() > 0 && !status.equals(a.getStatus())) continue;
            Package p = store.findPackageById(a.getPackageId());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", a.getId()); m.put("packageName", p == null ? "" : p.getName());
            m.put("examDate", a.getExamDate()); m.put("timeSlot", a.getTimeSlot());
            m.put("status", a.getStatus()); m.put("totalPrice", a.getTotalPrice());
            m.put("createdAt", a.getCreatedAt()); m.put("rescheduleCount", a.getRescheduleCount());
            out.add(m);
        }
        Collections.reverse(out);
        return out;
    }

    /** FR-08 / BR-05：体检日期当日 00:00 前可取消，取消立即释放名额。 */
    public void cancel(int patientId, int appointmentId) {
        Appointment a = store.findAppointmentById(appointmentId);
        if (a == null) throw new BizException(404, "预约单不存在");
        if (a.getPatientId() != patientId) throw new BizException(403, "无权操作他人预约单");
        if (!"待体检".equals(a.getStatus())) throw new BizException("仅待体检的预约可以取消");
        if (!LocalDate.now().isBefore(LocalDate.parse(a.getExamDate()))) {
            throw new BizException("体检日期当日 00:00 起不可取消，请联系体检中心");
        }
        a.setStatus("已取消");
        store.releaseSlot(a.getExamDate(), a.getTimeSlot());
        // 取消预约联动支付退款
        paymentService.refundForAppointment(a.getId(), "患者取消预约");
        store.log("患者" + patientId, "取消预约", "预约单" + a.getId(), "名额已释放，费用原路退回");
    }

    /** FR-09 / BR-05：改约限一次，释放原时段并占用新时段。 */
    public Appointment reschedule(int patientId, int appointmentId, String examDate, String timeSlot) {
        Appointment a = store.findAppointmentById(appointmentId);
        if (a == null) throw new BizException(404, "预约单不存在");
        if (a.getPatientId() != patientId) throw new BizException(403, "无权操作他人预约单");
        if (!"待体检".equals(a.getStatus())) throw new BizException("仅待体检的预约可以改约");
        if (a.getRescheduleCount() >= 1) throw new BizException("每张预约单仅允许改约一次");
        if (!LocalDate.now().isBefore(LocalDate.parse(a.getExamDate()))) {
            throw new BizException("体检日期当日 00:00 起不可改约");
        }
        if (!store.occupySlot(examDate, timeSlot)) throw new BizException("该时段已约满，请选择其他日期或时段");
        store.releaseSlot(a.getExamDate(), a.getTimeSlot());
        a.setExamDate(examDate); a.setTimeSlot(timeSlot);
        a.setRescheduleCount(a.getRescheduleCount() + 1);
        store.log("患者" + patientId, "改约", "预约单" + a.getId(), examDate + " " + timeSlot);
        return a;
    }

    // ---------------- 建档与家庭成员 ----------------

    public Map<String, Object> profile(int patientId) {
        Patient p = store.findPatientById(patientId);
        if (p == null) throw new BizException(404, "患者档案不存在");
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", p.getId()); m.put("name", p.getName());
        m.put("idCard", mask(p.getIdCard())); m.put("gender", p.getGender());
        m.put("birthDate", p.getBirthDate()); m.put("phone", mask(p.getPhone()));
        m.put("memberOf", p.getMemberOf());
        return m;
    }

    private String mask(String s) {
        if (s == null || s.length() < 7) return s == null ? "" : s;
        return s.substring(0, 3) + "****" + s.substring(s.length() - 4);
    }

    /** FR-02 实名建档：校验身份证格式与唯一性，自动推算性别与年龄。 */
    public void saveProfile(int patientId, String name, String idCard, String phone) {
        if (idCard == null || !idCard.matches("\\d{17}[0-9Xx]")) {
            throw new BizException("身份证号格式不正确，请填写 18 位身份证号");
        }
        if (phone != null && phone.length() > 0 && !phone.matches("1\\d{10}")) {
            throw new BizException("手机号格式不正确，请填写 11 位手机号");
        }
        for (Patient p : store.listPatients()) {
            if (p.getId() != patientId && idCard.equals(p.getIdCard())) {
                throw new BizException("该身份证号已建档，同一身份证只对应一个患者档案");
            }
        }
        Patient p = store.findPatientById(patientId);
        if (p == null) throw new BizException(404, "患者档案不存在");
        p.setName(name); p.setIdCard(idCard); p.setPhone(phone);
        int yy = Integer.parseInt(idCard.substring(6, 10));
        int mm = Integer.parseInt(idCard.substring(10, 12));
        int dd = Integer.parseInt(idCard.substring(12, 14));
        p.setBirthDate(String.format("%04d-%02d-%02d", yy, mm, dd));
        p.setGender(Integer.parseInt(idCard.substring(16, 17)) % 2 == 1 ? "男" : "女");
        store.log(name, "实名建档", "患者" + patientId, "身份证校验与性别推算完成");
    }

    /** FR-03 家庭成员：主账号最多 5 名成员，仅已授权成员报告可见（BR-07）。 */
    public List<Map<String, Object>> familyMembers(int patientId) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Patient p : store.listPatients()) {
            if (p.getMemberOf() != null && p.getMemberOf() == patientId) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("id", p.getId()); m.put("name", p.getName());
                m.put("gender", p.getGender()); m.put("idCard", mask(p.getIdCard()));
                m.put("authorized", true);
                out.add(m);
            }
        }
        return out;
    }

    // ---------------- 报告 ----------------

    private boolean visible(int patientId, int ownerId) {
        if (patientId == ownerId) return true;
        Patient p = store.findPatientById(ownerId);
        return p != null && p.getMemberOf() != null && p.getMemberOf() == patientId;
    }

    /** FR-11 / BR-07：只返回已发布且本人或已授权家庭成员的报告。 */
    public List<Map<String, Object>> listReports(int patientId) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Report r : store.listReports()) {
            if (!"已发布".equals(r.getStatus()) || !visible(patientId, r.getPatientId())) continue;
            ExamRecord rec = store.findRecordById(r.getRecordId());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", r.getId()); m.put("recordId", r.getRecordId());
            m.put("examDate", rec == null ? "" : rec.getExamDate());
            m.put("conclusion", r.getConclusion());
            m.put("publishTime", r.getPublishTime()); m.put("version", r.getVersion());
            out.add(m);
        }
        Collections.reverse(out);
        return out;
    }

    /** FR-12 / FR-32：报告详情，含项目结果、异常标识、科室小结、总检结论与建议。 */
    public Map<String, Object> reportDetail(int patientId, int reportId) {
        Report r = store.findReportById(reportId);
        if (r == null) throw new BizException(404, "报告不存在");
        if (!"已发布".equals(r.getStatus()) || !visible(patientId, r.getPatientId())) {
            throw new BizException(403, "报告未发布或无权查看该报告");
        }
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", r.getId()); m.put("recordId", r.getRecordId());
        m.put("summary", r.getSummary()); m.put("conclusion", r.getConclusion());
        m.put("advice", r.getAdvice()); m.put("version", r.getVersion());
        m.put("publishTime", r.getPublishTime()); m.put("auditTime", r.getAuditTime());
        List<Map<String, Object>> details = new ArrayList<Map<String, Object>>();
        for (ResultDetail d : store.listResults()) {
            if (!d.getRecordId().equals(r.getRecordId())) continue;
            CheckItem it = store.findItemById(d.getItemId());
            Map<String, Object> x = new LinkedHashMap<String, Object>();
            x.put("itemId", d.getItemId());
            x.put("name", it == null ? "" : it.getName());
            x.put("dept", it == null ? "" : it.getDept());
            x.put("unit", it == null ? "" : it.getUnit());
            x.put("refRange", it == null ? "" : it.getRefRange());
            x.put("value", d.getValue()); x.put("flag", d.getFlag());
            x.put("deptSummary", d.getDeptSummary());
            details.add(x);
        }
        m.put("details", details);
        return m;
    }

    /** FR-13 / BR-10：同一指标跨次对比，至少支持最近 5 次。 */
    public Map<String, Object> compare(int patientId, int itemId) {
        CheckItem it = store.findItemById(itemId);
        if (it == null) throw new BizException(404, "检查项目不存在");
        List<Map<String, Object>> series = new ArrayList<Map<String, Object>>();
        List<Report> rs = store.listReports();
        Collections.reverse(rs);
        for (Report r : rs) {
            if (!"已发布".equals(r.getStatus()) || !visible(patientId, r.getPatientId())) continue;
            for (ResultDetail d : store.listResults()) {
                if (d.getRecordId().equals(r.getRecordId()) && d.getItemId() == itemId) {
                    ExamRecord rec = store.findRecordById(r.getRecordId());
                    Map<String, Object> x = new LinkedHashMap<String, Object>();
                    x.put("examDate", rec == null ? "" : rec.getExamDate());
                    x.put("value", d.getValue()); x.put("flag", d.getFlag());
                    series.add(x);
                    break;
                }
            }
            if (series.size() >= 5) break;
        }
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("itemId", itemId); m.put("itemName", it.getName());
        m.put("unit", it.getUnit()); m.put("refRange", it.getRefRange());
        m.put("series", series);
        return m;
    }
}
