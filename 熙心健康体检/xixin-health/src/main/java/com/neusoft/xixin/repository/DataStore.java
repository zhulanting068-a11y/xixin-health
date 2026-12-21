package com.neusoft.xixin.repository;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.model.*;
import com.neusoft.xixin.model.Package;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 线程安全内存仓储 + 课程要求的初始数据（需求规格说明书 6.8）。
 * 分层结构中的「数据层」：Service 只通过本类访问数据，Controller 不直接访问。
 * 号源采用 synchronized + 原子计数，保证并发提交不超卖（BR-01）。
 */
@Repository
public class DataStore {

    private final List<Patient> patients = new ArrayList<Patient>();
    private final List<Package> packages = new ArrayList<Package>();
    private final List<CheckItem> items = new ArrayList<CheckItem>();
    private final List<Doctor> doctors = new ArrayList<Doctor>();
    private final List<Appointment> appointments = new ArrayList<Appointment>();
    private final List<ExamRecord> records = new ArrayList<ExamRecord>();
    private final List<ResultDetail> results = new ArrayList<ResultDetail>();
    private final List<Report> reports = new ArrayList<Report>();
    private final List<TimeSlot> slots = new ArrayList<TimeSlot>();
    private final List<CriticalRule> criticalRules = new ArrayList<CriticalRule>();
    private final List<Payment> payments = new ArrayList<Payment>();
    private final List<OperationLog> logs = new ArrayList<OperationLog>();
    private final Map<String, String> tokens = new ConcurrentHashMap<String, String>();

    private final AtomicInteger appointmentSeq = new AtomicInteger(10001);
    private final AtomicInteger reportSeq = new AtomicInteger(5001);
    private final AtomicInteger recordSeq = new AtomicInteger(1);
    private final AtomicInteger paymentSeq = new AtomicInteger(70001);
    private final AtomicInteger logSeq = new AtomicInteger(1);

    private static final String[] SLOT_TIMES = {
        "上午 08:00-09:00", "上午 09:00-10:00", "下午 13:30-14:30", "下午 14:30-15:30"
    };
    private static final String[] DEPTS = {"内科", "外科", "检验科", "影像科", "五官科", "心电科"};

    public DataStore() {
        seedPackages();
        seedItems();
        seedDoctors();
        seedPatients();
        seedCriticalRules();
        seedSlotsAndAppointments();
        seedHistoryReports();
        seedPayments();
        log("system", "初始化", "演示数据", "载入 12 套餐 / 120 项目 / 30 患者 / 10 医生账号");
    }

    // ---------------- 初始数据 ----------------

    private void seedPackages() {
        String[] names = {"入职体检基础套餐", "白领常规体检套餐", "女性关爱体检套餐", "男性健康体检套餐",
                "中老年深度体检套餐", "女性两癌筛查套餐", "入职体检升级套餐", "男性肿瘤筛查套餐",
                "女性孕前检查套餐", "心脑血管专项套餐", "青少年成长体检套餐", "VIP 全面体检套餐"};
        String[] types = {"入职", "常规", "专项", "专项", "深度", "专项", "入职", "专项", "专项", "专项", "常规", "深度"};
        for (int i = 1; i <= 12; i++) {
            Package p = new Package();
            p.setId(i);
            p.setName(names[i - 1]);
            p.setType(types[i - 1]);
            // 6.8：3 的倍数限女性，除以 3 余 1 限男性，其余不限
            p.setGenderLimit(i % 3 == 0 ? "女" : (i % 3 == 1 ? "男" : "不限"));
            p.setAgeMin(i % 3 == 0 ? 18 : 16);
            p.setAgeMax(75);
            p.setPrice(199.0 + i * 88.0);
            List<Integer> ids = new ArrayList<Integer>();
            for (int j = 0; j < 10; j++) {
                ids.add(((i - 1) * 10 + j) % 120 + 1);
            }
            p.setItemIds(ids);
            packages.add(p);
        }
    }

    private void seedItems() {
        String[] deptNames = {"内科", "外科", "检验科", "影像科", "五官科", "心电科"};
        String[] textNames = {"内科查体描述", "外科查体描述", "腹部超声描述", "胸片描述", "心电图描述",
                "眼科检查描述", "耳鼻喉检查描述", "口腔科描述", "妇科检查描述", "甲状腺触诊描述"};
        for (int i = 1; i <= 120; i++) {
            CheckItem it = new CheckItem();
            it.setId(i);
            it.setCode(String.format("CI%03d", i));
            it.setDept(deptNames[(i - 1) % deptNames.length]);
            it.setPrice(15.0 + (i % 8) * 10.0);
            it.setGenderLimit(i % 7 == 0 ? (i % 2 == 0 ? "男" : "女") : "不限");
            if (i <= 80) {           // 数值型 80 项
                it.setType("数值");
                it.setName(numericName(i));
                it.setUnit(numericUnit(i));
                double low = 2.0 + (i % 10);
                double high = low + 8.0 + (i % 5);
                // 20 项参考范围按性别区分
                if (i <= 20) { low = low - 0.5; high = high - 0.5; }
                it.setRefLow(low);
                it.setRefHigh(high);
                it.setRefRange(String.format("%.1f-%.1f", low, high));
            } else if (i <= 110) {   // 文本型 30 项
                it.setType("文本");
                it.setName(textNames[(i - 81) % textNames.length] + " " + ((i - 81) / textNames.length + 1));
                it.setUnit("");
                it.setRefRange("未见异常");
            } else {                 // 选择型 10 项
                it.setType("选择");
                it.setName("选择型检查项 " + (i - 110));
                it.setUnit("");
                it.setRefRange("正常/异常");
            }
            // 互斥组演示：胸部 X 光与胸部 CT（BR-04）
            if (i == 9 || i == 19) { it.setExcludeGroup("胸部影像"); it.setName(i == 9 ? "胸部 X 光" : "胸部 CT"); }
            items.add(it);
        }
    }

    private String numericName(int i) {
        String[] base = {"白细胞计数", "红细胞计数", "血红蛋白", "空腹血糖", "总胆固醇", "甘油三酯",
                "谷丙转氨酶", "肌酐", "尿素氮", "收缩压", "舒张压", "心率", "体重指数",
                "总蛋白", "白蛋白", "血小板", "尿酸", "低密度脂蛋白", "高密度脂蛋白", "甲胎蛋白"};
        return base[(i - 1) % base.length] + (i > 20 ? "·" + i : "");
    }

    private String numericUnit(int i) {
        String[] u = {"10^9/L", "10^12/L", "g/L", "mmol/L", "mmol/L", "mmol/L",
                "U/L", "umol/L", "mmol/L", "mmHg", "mmHg", "次/分", "kg/m2",
                "g/L", "g/L", "10^9/L", "umol/L", "mmol/L", "mmol/L", "ng/mL"};
        return u[(i - 1) % u.length];
    }

    private void seedDoctors() {
        addDoctor(1, "doctor1", "123", "李内科", "分科医生", "内科");
        addDoctor(2, "doctor2", "123", "王外科", "分科医生", "外科");
        addDoctor(3, "doctor3", "123", "张检验", "分科医生", "检验科");
        addDoctor(4, "doctor4", "123", "刘影像", "分科医生", "影像科");
        addDoctor(5, "doctor5", "123", "陈五官", "分科医生", "五官科");
        addDoctor(6, "doctor6", "123", "赵心电", "分科医生", "心电科");
        addDoctor(7, "chief1", "123", "孙总检", "总检医生", "总检室");
        addDoctor(8, "chief2", "123", "周总检", "总检医生", "总检室");
        addDoctor(9, "nurse", "123", "郑登记", "登记护士", "登记处");
        addDoctor(10, "zzj", "123", "朱管理员", "系统管理员", "信息科");
    }

    private void addDoctor(int id, String u, String p, String n, String r, String d) {
        Doctor doc = new Doctor();
        doc.setId(id); doc.setUsername(u); doc.setPassword(p); doc.setName(n); doc.setRole(r); doc.setDept(d);
        doctors.add(doc);
    }

    private void seedPatients() {
        for (int i = 1; i <= 30; i++) {
            Patient p = new Patient();
            p.setId(2026000 + i);
            p.setName(patientName(i));
            String seq = String.format("%06d", i);
            p.setIdCard("210102199" + (i % 2 == 0 ? "0" : "1") + String.format("%02d", i % 12 + 1)
                    + String.format("%02d", i % 28 + 1) + seq.substring(0, 4));
            p.setGender(i % 2 == 0 ? "女" : "男");
            p.setBirthDate("199" + (i % 9) + "-" + String.format("%02d", i % 12 + 1) + "-" + String.format("%02d", i % 28 + 1));
            p.setPhone("138" + String.format("%08d", i * 1111));
            p.setOpenid("wx_openid_" + String.format("%03d", i));
            patients.add(p);
        }
        // 2026001 已授权 1 名家庭成员
        Patient member = new Patient();
        member.setId(2026031); member.setName("张小家属"); member.setIdCard("210102201505060021");
        member.setGender("女"); member.setBirthDate("2015-05-06"); member.setPhone("13800000031");
        member.setOpenid("wx_openid_031"); member.setMemberOf(2026001);
        patients.add(member);
    }

    private String patientName(int i) {
        String[] x = {"张", "李", "王", "赵", "刘", "陈", "杨", "黄", "周", "吴"};
        String[] m = {"伟", "芳", "娜", "敏", "静", "磊", "洋", "艳", "勇", "军"};
        return x[(i - 1) % 10] + m[(i - 1) / 10 % 10] + (i > 20 ? "" : "体检");
    }

    private void seedCriticalRules() {
        String[][] r = {
            {"收缩压", "90", "180", "血压达到危急值，请立即复核并通知总检医生"},
            {"空腹血糖", "2.8", "16.7", "血糖达到危急值，建议立即复查并临床干预"},
            {"血红蛋白", "60", "200", "血红蛋白达到危急值，请立即复核"},
            {"肌酐", "20", "450", "肌酐达到危急值，提示肾功能异常"},
            {"谷丙转氨酶", "5", "400", "转氨酶达到危急值，请结合临床"}
        };
        for (int i = 0; i < r.length; i++) {
            CriticalRule c = new CriticalRule();
            c.setId(i + 1); c.setItemName(r[i][0]);
            c.setLow(Double.parseDouble(r[i][1])); c.setHigh(Double.parseDouble(r[i][2]));
            c.setMessage(r[i][3]);
            criticalRules.add(c);
        }
    }

    private void seedSlotsAndAppointments() {
        LocalDate today = LocalDate.now();
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int d = 1; d <= 14; d++) {
            String date = today.plusDays(d).format(f);
            for (int t = 0; t < SLOT_TIMES.length; t++) {
                TimeSlot s = new TimeSlot();
                s.setDate(date); s.setTime(SLOT_TIMES[t]); s.setCapacity(5);
                // 首日首时段仅剩 1 位，次时段已约满（验证 BR-01 两种场景）
                if (d == 1 && t == 0) s.setUsed(4);
                if (d == 1 && t == 1) s.setUsed(5);
                slots.add(s);
            }
        }
        // 已有预约单：3 张待体检，1 张已完成，1 张已取消
        addSeedAppointment(2026001, 1, today.plusDays(1).format(f), SLOT_TIMES[0], "待体检");
        addSeedAppointment(2026003, 3, today.plusDays(2).format(f), SLOT_TIMES[2], "待体检");
        addSeedAppointment(2026005, 5, today.plusDays(3).format(f), SLOT_TIMES[3], "待体检");
        addSeedAppointment(2026007, 7, today.minusDays(3).format(f), SLOT_TIMES[0], "已完成");
        addSeedAppointment(2026009, 9, today.minusDays(2).format(f), SLOT_TIMES[1], "已取消");
    }

    private void addSeedAppointment(int pid, int pkg, String date, String time, String status) {
        Appointment a = new Appointment();
        a.setId(appointmentSeq.getAndIncrement());
        a.setPatientId(pid); a.setPackageId(pkg);
        a.setExtraItemIds(new ArrayList<Integer>());
        a.setExamDate(date); a.setTimeSlot(time); a.setStatus(status);
        a.setCreatedAt(date + " 09:00:00"); a.setRescheduleCount(0);
        Package p = findPackageById(pkg);
        a.setTotalPrice(p == null ? 0 : p.getPrice());
        appointments.add(a);
    }

    private void seedHistoryReports() {
        // 2026002 有 3 次历史体检记录（6.8 / BR-10 / FR-13）
        LocalDate today = LocalDate.now();
        for (int k = 0; k < 3; k++) {
            int rid = reportSeq.getAndIncrement();
            String date = today.minusDays(90L * (k + 1)).toString();
            ExamRecord rec = new ExamRecord();
            rec.setId(String.format("TJ%s%03d", date.replace("-", ""), k + 1));
            rec.setAppointmentId(0); rec.setPatientId(2026002); rec.setExamDate(date);
            rec.setStatus("已发布"); rec.setCreatedAt(date + " 08:30:00");
            Map<String, Integer> prog = new LinkedHashMap<String, Integer>();
            for (String d : DEPTS) prog.put(d, 10);
            rec.setDeptProgress(prog);
            records.add(rec);
            Report r = new Report();
            r.setId(rid); r.setRecordId(rec.getId()); r.setPatientId(2026002);
            r.setSummary("各科室检查已完成，主要指标基本正常，详见结论。");
            r.setConclusion("本次体检未见重大异常，建议保持规律作息与均衡饮食。");
            r.setAdvice("1. 每年定期体检一次；\n2. 适度运动，控制体重；\n3. 如有不适及时就诊。");
            r.setVersion(1); r.setStatus("已发布"); r.setAuditDoctorId(7);
            r.setAuditTime(date + " 15:00:00"); r.setPublishTime(date + " 16:00:00");
            reports.add(r);
            for (int i = 1; i <= 12; i++) {
                ResultDetail d = new ResultDetail();
                d.setRecordId(rec.getId()); d.setItemId(i);
                CheckItem it = findItemById(i);
                double v = it.getRefLow() + (it.getRefHigh() - it.getRefLow()) * (0.4 + k * 0.1);
                d.setValue(String.format("%.1f", v)); d.setFlag("正常");
                d.setDoctorId(1 + (i % 6)); d.setCheckedAt(date + " 10:00:00");
                results.add(d);
            }
        }
    }

    /** 为历史种子预约生成对应支付单：已支付 / 待支付 / 已退款各种状态都演示到。 */
    private void seedPayments() {
        int n = 0;
        for (Appointment a : appointments) {
            Payment p = new Payment();
            p.setId(paymentSeq.getAndIncrement());
            p.setAppointmentId(a.getId());
            p.setPatientId(a.getPatientId());
            p.setAmount(a.getTotalPrice());
            p.setMethod(n % 2 == 0 ? "微信支付" : "线下支付");
            String st = "待体检".equals(a.getStatus()) ? "已支付"
                      : "已完成".equals(a.getStatus()) ? "已支付" : "已取消";
            p.setStatus(st);
            p.setOutTradeNo(String.format("XX%012d", p.getId()));
            p.setCreatedAt(a.getCreatedAt());
            if ("已支付".equals(st)) {
                p.setTransactionId(String.format("WX2026%010d", p.getId()));
                p.setPaidAt(a.getCreatedAt());
            }
            payments.add(p);
            n++;
        }
    }

    // ---------------- 查询 ----------------

    public synchronized List<Patient> listPatients() { return new ArrayList<Patient>(patients); }
    public synchronized List<Package> listPackages() { return new ArrayList<Package>(packages); }
    public synchronized List<CheckItem> listItems() { return new ArrayList<CheckItem>(items); }
    public synchronized List<Doctor> listDoctors() { return new ArrayList<Doctor>(doctors); }
    public synchronized List<Appointment> listAppointments() { return new ArrayList<Appointment>(appointments); }
    public synchronized List<ExamRecord> listRecords() { return new ArrayList<ExamRecord>(records); }
    public synchronized List<ResultDetail> listResults() { return new ArrayList<ResultDetail>(results); }
    public synchronized List<Report> listReports() { return new ArrayList<Report>(reports); }
    public synchronized List<TimeSlot> listSlots() { return new ArrayList<TimeSlot>(slots); }
    public synchronized List<CriticalRule> listCriticalRules() { return new ArrayList<CriticalRule>(criticalRules); }
    public synchronized List<Payment> listPayments() { return new ArrayList<Payment>(payments); }
    public synchronized List<OperationLog> listLogs() { return new ArrayList<OperationLog>(logs); }

    public synchronized Patient findPatientById(int id) {
        for (Patient p : patients) if (p.getId() == id) return p;
        return null;
    }
    public synchronized Patient findPatientByIdCard(String idCard) {
        for (Patient p : patients) if (idCard != null && idCard.equals(p.getIdCard())) return p;
        return null;
    }
    public synchronized Patient findPatientByPhone(String phone) {
        for (Patient p : patients) if (phone != null && phone.equals(p.getPhone())) return p;
        return null;
    }
    public synchronized Doctor findDoctorByUsername(String u) {
        for (Doctor d : doctors) if (u != null && u.equals(d.getUsername())) return d;
        return null;
    }
    public synchronized Doctor findDoctorById(int id) {
        for (Doctor d : doctors) if (d.getId() == id) return d;
        return null;
    }
    public synchronized Package findPackageById(int id) {
        for (Package p : packages) if (p.getId() == id) return p;
        return null;
    }
    public synchronized CheckItem findItemById(int id) {
        for (CheckItem i : items) if (i.getId() == id) return i;
        return null;
    }
    public synchronized Appointment findAppointmentById(int id) {
        for (Appointment a : appointments) if (a.getId() == id) return a;
        return null;
    }
    public synchronized ExamRecord findRecordById(String id) {
        for (ExamRecord r : records) if (id != null && id.equals(r.getId())) return r;
        return null;
    }
    public synchronized Report findReportById(int id) {
        for (Report r : reports) if (r.getId() == id) return r;
        return null;
    }
    public synchronized Payment findPaymentById(int id) {
        for (Payment p : payments) if (p.getId() == id) return p;
        return null;
    }
    public synchronized Payment findPaymentByAppointment(int appointmentId) {
        for (Payment p : payments) if (p.getAppointmentId() == appointmentId) return p;
        return null;
    }
    public synchronized TimeSlot findSlot(String date, String time) {
        for (TimeSlot s : slots) if (s.getDate().equals(date) && s.getTime().equals(time)) return s;
        return null;
    }

    // ---------------- 写入 ----------------

    /** 原子预占号源：余位为 0 时拒绝，提交时再次校验（BR-01）。 */
    public synchronized boolean occupySlot(String date, String time) {
        TimeSlot s = findSlot(date, time);
        if (s == null) throw new BizException("该日期或时段不可预约");
        if (s.getUsed() >= s.getCapacity()) return false;
        s.setUsed(s.getUsed() + 1);
        return true;
    }

    public synchronized void releaseSlot(String date, String time) {
        TimeSlot s = findSlot(date, time);
        if (s != null && s.getUsed() > 0) s.setUsed(s.getUsed() - 1);
    }

    public synchronized void addPatient(Patient p) {
        if (p.getId() <= 0 || findPatientById(p.getId()) != null) {
            int id = 2026100 + patients.size();
            while (findPatientById(id) != null) id++;
            p.setId(id);
        }
        patients.add(p);
    }

    public synchronized void addAppointment(Appointment a) {
        a.setId(appointmentSeq.getAndIncrement());
        appointments.add(a);
    }
    public synchronized void addRecord(ExamRecord r) { records.add(r); }
    public synchronized void addResult(ResultDetail d) {
        // 同一体检号同一项目只保留最新结果
        Iterator<ResultDetail> it = results.iterator();
        while (it.hasNext()) {
            ResultDetail x = it.next();
            if (x.getRecordId().equals(d.getRecordId()) && x.getItemId() == d.getItemId()) it.remove();
        }
        results.add(d);
    }
    public synchronized void addReport(Report r) { r.setId(reportSeq.getAndIncrement()); reports.add(r); }
    public synchronized void addPackage(Package p) { p.setId(packages.size() + 1); packages.add(p); }
    public synchronized void addPayment(Payment p) { p.setId(paymentSeq.getAndIncrement()); payments.add(p); }

    public synchronized void log(String operator, String action, String target, String detail) {
        OperationLog l = new OperationLog();
        l.setId(logSeq.getAndIncrement()); l.setOperator(operator); l.setAction(action);
        l.setTarget(target); l.setDetail(detail);
        l.setTime(java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        logs.add(0, l);
    }

    public int nextRecordSeq() { return recordSeq.getAndIncrement(); }

    public void putToken(String token, String identity) { tokens.put(token, identity); }
    public String getTokenIdentity(String token) { return token == null ? null : tokens.get(token); }
    public void removeToken(String token) { if (token != null) tokens.remove(token); }

    public static String[] slotTimes() { return SLOT_TIMES.clone(); }
    public static String[] depts() { return DEPTS.clone(); }
}
