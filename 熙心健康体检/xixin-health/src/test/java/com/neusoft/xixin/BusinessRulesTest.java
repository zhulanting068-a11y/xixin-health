package com.neusoft.xixin;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.model.*;
import com.neusoft.xixin.model.Package;
import com.neusoft.xixin.repository.DataStore;
import com.neusoft.xixin.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** 业务规则 BR-01 ~ BR-10 与端到端闭环单元测试（不启动 Web 容器，独立内存仓储）。 */
public class BusinessRulesTest {

    private DataStore store;
    private PatientService patientService;
    private DoctorService doctorService;
    private AdminService adminService;
    private AuthService authService;
    private AiService aiService;
    private PaymentService paymentService;

    @BeforeEach
    public void setUp() {
        store = new DataStore();
        paymentService = inject(new PaymentService());
        patientService = inject(new PatientService());
        ReflectionTestUtils.setField(patientService, "paymentService", paymentService);
        doctorService = inject(new DoctorService());
        adminService = inject(new AdminService());
        authService = inject(new AuthService());
        aiService = inject(new AiService());
        ReflectionTestUtils.setField(aiService, "apiKey", "");
        ReflectionTestUtils.setField(aiService, "model", "deepseek-chat");
    }

    private <T> T inject(T service) {
        ReflectionTestUtils.setField(service, "store", store);
        return service;
    }

    private Doctor doctor(int id) { return store.findDoctorById(id); }
    private String date(int plusDays) { return LocalDate.now().plusDays(plusDays).toString(); }
    private Map<String, Object> loginPatient(int id) {
        return authService.patientLogin(null, id);
    }
    private String doctorToken(String username) {
        return (String) authService.doctorLogin(username, "123").get("token");
    }
    private String adminToken() {
        return (String) authService.adminLogin("zzj", "123").get("token");
    }
    private String patientToken(int id) {
        return (String) loginPatient(id).get("token");
    }

    @Test
    public void testSeedDataMatchesRequirement68() {
        assertEquals(12, store.listPackages().size());
        assertEquals(120, store.listItems().size());
        assertEquals(80, store.listItems().stream().filter(i -> "数值".equals(i.getType())).count());
        assertEquals(30, store.listItems().stream().filter(i -> "文本".equals(i.getType())).count());
        assertEquals(10, store.listItems().stream().filter(i -> "选择".equals(i.getType())).count());
        assertEquals(10, store.listDoctors().size());
        assertEquals(31, store.listPatients().size());
        assertEquals(56, store.listSlots().size());
        assertEquals(5, store.listCriticalRules().size());
        assertEquals(3, store.listReports().stream().filter(r -> "已发布".equals(r.getStatus())).count());
        // 3 的倍数限女，除以 3 余 1 限男
        for (Package p : store.listPackages()) {
            assertEquals(p.getId() % 3 == 0 ? "女" : (p.getId() % 3 == 1 ? "男" : "不限"), p.getGenderLimit());
        }
    }

    @Test
    public void testBr01SlotFullAndAtomicOccupy() throws Exception {
        TimeSlot first = store.findSlot(date(1), "上午 08:00-09:00");
        assertEquals(1, first.getCapacity() - first.getUsed());
        TimeSlot full = store.findSlot(date(1), "上午 09:00-10:00");
        assertFalse(store.occupySlot(full.getDate(), full.getTime()));

        // 10 线程抢最后 1 个名额，只能成功 1 次
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<Future<?>>();
        for (int i = 0; i < 10; i++) {
            futures.add(pool.submit(() -> {
                try { start.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                if (store.occupySlot(first.getDate(), first.getTime())) ok.incrementAndGet();
            }));
        }
        start.countDown();
        for (Future<?> f : futures) f.get(5, TimeUnit.SECONDS);
        pool.shutdown();
        assertEquals(1, ok.get());
        assertEquals(first.getCapacity(), first.getUsed());
    }

    @Test
    public void testBr02RealNameAndOneAppointmentPerDay() {
        int pid = 2026002;
        // 首次微信登录创建的新用户尚未实名建档
        int freshId = (Integer) authService.patientLogin("wx_new_test", null).get("patientId");
        BizException ex = assertThrows(BizException.class, () -> patientService.submit(freshId, 2, null, date(4), "上午 08:00-09:00"));
        assertTrue(ex.getMessage().contains("实名建档"));

        patientService.saveProfile(freshId, "新用户", "210102199001010011", "13900000011");
        BizException dup = assertThrows(BizException.class,
                () -> patientService.saveProfile(2026102, "重复身份证", "210102199001010011", "13900000012"));
        assertTrue(dup.getMessage().contains("已建档"));

        patientService.submit(pid, 2, null, date(4), "上午 08:00-09:00");
        BizException again = assertThrows(BizException.class,
                () -> patientService.submit(pid, 5, null, date(4), "上午 09:00-10:00"));
        assertTrue(again.getMessage().contains("当日已有预约"));
    }

    @Test
    public void testBr03PackageAndExtraGenderLimit() {
        // 2026001 男，套餐 3 限女
        BizException pkg = assertThrows(BizException.class,
                () -> patientService.submit(2026001, 3, null, date(5), "上午 08:00-09:00"));
        assertTrue(pkg.getMessage().contains("仅限女性"));
        // 女性患者加选仅限男性的项目 14（14 % 7 = 0 且偶数 → 限男）
        BizException extra = assertThrows(BizException.class,
                () -> patientService.submit(2026002, 2, Collections.singletonList(14), date(5), "上午 08:00-09:00"));
        assertTrue(extra.getMessage().contains("仅限男性"));
    }

    @Test
    public void testBr04ExclusiveItems() {
        // 套餐 1 含项目 9「胸部 X 光」，加项 19「胸部 CT」属同一互斥组
        BizException ex = assertThrows(BizException.class,
                () -> patientService.submit(2026001, 1, Collections.singletonList(19), date(6), "上午 08:00-09:00"));
        assertTrue(ex.getMessage().contains("互斥"));
    }

    @Test
    public void testBr05CancelReleasesSlotAndRescheduleOnce() {
        Appointment a = patientService.submit(2026002, 2, null, date(6), "上午 08:00-09:00");
        int remainBefore = store.findSlot(a.getExamDate(), a.getTimeSlot()).getCapacity()
                - store.findSlot(a.getExamDate(), a.getTimeSlot()).getUsed();
        patientService.cancel(2026002, a.getId());
        assertEquals("已取消", store.findAppointmentById(a.getId()).getStatus());
        assertEquals(remainBefore + 1, store.findSlot(a.getExamDate(), a.getTimeSlot()).getCapacity()
                - store.findSlot(a.getExamDate(), a.getTimeSlot()).getUsed());

        Appointment b = patientService.submit(2026002, 2, null, date(6), "上午 08:00-09:00");
        Appointment moved = patientService.reschedule(2026002, b.getId(), date(7), "上午 09:00-10:00");
        assertEquals(1, moved.getRescheduleCount());
        assertEquals(date(7), moved.getExamDate());
        BizException second = assertThrows(BizException.class,
                () -> patientService.reschedule(2026002, b.getId(), date(8), "下午 13:30-14:30"));
        assertTrue(second.getMessage().contains("仅允许改约一次"));
    }

    @Test
    public void testBr06PublishRequiresAllResultsAndTwoLevelAudit() {
        Doctor nurse = doctor(9), chief = doctor(7);
        Appointment a = patientService.submit(2026002, 2, null, date(7), "上午 08:00-09:00");
        ExamRecord rec = doctorService.checkIn(a.getId(), nurse);
        doctorService.saveConclusion(rec.getId(), null, null, null, chief);
        assertEquals("待终审", doctorService.audit(rec.getId(), 1, true, "", chief).get("recordStatus"));
        doctorService.audit(rec.getId(), 2, true, "", chief);

        BizException missing = assertThrows(BizException.class, () -> doctorService.publish(rec.getId(), chief));
        assertTrue(missing.getMessage().contains("未录入结果"));

        Package pkg = store.findPackageById(2);
        for (Integer itemId : pkg.getItemIds()) {
            CheckItem it = store.findItemById(itemId);
            String v = "数值".equals(it.getType())
                    ? String.format("%.1f", (it.getRefLow() + it.getRefHigh()) / 2) : "未见异常";
            doctorService.saveResult(rec.getId(), itemId, v, chief);
        }
        Report r = doctorService.publish(rec.getId(), chief);
        assertEquals("已发布", r.getStatus());
        assertEquals(1, patientService.listReports(2026002).stream().filter(x -> x.get("id").equals(r.getId())).count());
    }

    @Test
    public void testBr07ReportVisibilityAndFamilyAuthorization() {
        // 本人可见历史报告，非本人不可见
        assertTrue(patientService.listReports(2026001).isEmpty());
        assertEquals(3, patientService.listReports(2026002).size());
        BizException denied = assertThrows(BizException.class,
                () -> patientService.reportDetail(2026001, 5001));
        assertTrue(denied.getMessage().contains("无权"));
        // 未发布报告对任何患者不可见
        BizException unpublished = assertThrows(BizException.class,
                () -> patientService.reportDetail(2026002, 9999));
        assertTrue(unpublished.getMessage().contains("不存在") || unpublished.getMessage().contains("无权"));
        // 2026001 已授权家属 2026031：为家属生成报告后主账号可见
        ExamRecord rec = new ExamRecord();
        rec.setId("TJTEST0001"); rec.setAppointmentId(0); rec.setPatientId(2026031);
        rec.setExamDate(date(0)); rec.setStatus("已发布"); rec.setDeptProgress(new HashMap<String, Integer>());
        store.addRecord(rec);
        Report r = new Report();
        r.setRecordId(rec.getId()); r.setPatientId(2026031); r.setStatus("已发布");
        r.setConclusion("家属报告结论"); r.setPublishTime("2026-12-18 10:00:00");
        store.addReport(r);
        assertEquals(r.getConclusion(), patientService.reportDetail(2026001, r.getId()).get("conclusion"));
        assertEquals(1, patientService.listReports(2026001).size());
    }

    @Test
    public void testBr08WithdrawVersionAndPublishedResultLocked() {
        Doctor chief = doctor(7);
        Report r = store.findReportById(5001);
        BizException locked = assertThrows(BizException.class,
                () -> doctorService.saveResult(r.getRecordId(), 1, "5.0", chief));
        assertTrue(locked.getMessage().contains("撤销"));
        doctorService.withdraw(5001, "结果录入有误需修订", chief);
        assertEquals(2, r.getVersion());
        assertNull(r.getPublishTime());
        assertTrue(store.listLogs().get(0).getDetail().contains("结果录入有误需修订"));
    }

    @Test
    public void testBr09NormalHighLowAndCriticalJudgement() {
        Doctor chief = doctor(7);
        Appointment a = patientService.submit(2026002, 2, null, date(9), "上午 08:00-09:00");
        ExamRecord rec = doctorService.checkIn(a.getId(), doctor(9));
        CheckItem glucose = store.findItemById(4); // 空腹血糖，危急值 2.8~16.7
        CheckItem wbc = store.findItemById(1);
        assertEquals("危急", doctorService.saveResult(rec.getId(), 4, "20.0", chief).getFlag());
        assertEquals("偏高", doctorService.saveResult(rec.getId(), 1, String.valueOf(wbc.getRefHigh() + 1), chief).getFlag());
        assertEquals("偏低", doctorService.saveResult(rec.getId(), 1, String.valueOf(wbc.getRefLow() - 1), chief).getFlag());
        assertEquals("正常", doctorService.saveResult(rec.getId(), 1, String.valueOf((wbc.getRefLow() + wbc.getRefHigh()) / 2), chief).getFlag());
        assertEquals("偏高", doctorService.saveResult(rec.getId(), 2, String.valueOf(store.findItemById(2).getRefHigh() + 1), chief).getFlag());
        assertTrue(doctorService.criticalAlerts().stream().anyMatch(m -> "危急".equals(m.get("flag"))));
    }

    @Test
    public void testPaymentFlowCreatePayRefundAndIsolation() {
        // 种子预约都有支付单
        assertEquals(5, store.listPayments().size());

        // 新预约自动生成待支付单
        Appointment a = patientService.submit(2026002, 2, null, date(11), "上午 08:00-09:00");
        Payment p = store.findPaymentByAppointment(a.getId());
        assertNotNull(p);
        assertEquals("待支付", p.getStatus());
        assertEquals(a.getTotalPrice(), p.getAmount(), 0.001);
        assertTrue(paymentService.isPaid(a.getId()) == false);

        // 支付完成
        Payment paid = paymentService.pay(2026002, p.getId(), "微信支付");
        assertEquals("已支付", paid.getStatus());
        assertNotNull(paid.getTransactionId());
        assertTrue(paymentService.isPaid(a.getId()));

        // 重复支付被拒
        BizException again = assertThrows(BizException.class,
                () -> paymentService.pay(2026002, p.getId(), "微信支付"));
        assertTrue(again.getMessage().contains("无法重复支付"));

        // 越权支付他人支付单
        BizException denied = assertThrows(BizException.class,
                () -> paymentService.pay(2026001, p.getId(), "微信支付"));
        assertTrue(denied.getMessage().contains("无权"));

        // 取消预约联动退款
        patientService.cancel(2026002, a.getId());
        assertEquals("已退款", store.findPaymentById(p.getId()).getStatus());
        assertNotNull(store.findPaymentById(p.getId()).getRefundedAt());

        // 支付记录按患者过滤
        assertFalse(paymentService.listByPatient(2026002, "已退款").isEmpty());
    }

    @Test
    public void testBr10HistoryAndCompare() {
        assertEquals(3, patientService.listReports(2026002).size());
        Map<String, Object> cmp = patientService.compare(2026002, 1);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> series = (List<Map<String, Object>>) cmp.get("series");
        assertEquals(3, series.size());
    }

    @Test
    public void testEndToEndClosedLoopAndThreeTokenIsolation() {
        String docToken = doctorToken("doctor1");
        String adminToken = adminToken();
        String patToken = patientToken(2026002);
        assertEquals("doctor:1", store.getTokenIdentity(docToken));
        assertEquals("admin:10", store.getTokenIdentity(adminToken));
        assertEquals("patient:2026002", store.getTokenIdentity(patToken));
        assertThrows(BizException.class, () -> authService.requirePatient(docToken));
        assertThrows(BizException.class, () -> authService.requireDoctor(adminToken));
        assertThrows(BizException.class, () -> authService.requireAdmin(patToken));

        Appointment a = patientService.submit(2026002, 2, null, date(10), "上午 08:00-09:00");
        ExamRecord rec = doctorService.checkIn(a.getId(), doctor(9));
        for (Integer itemId : store.findPackageById(2).getItemIds()) {
            CheckItem it = store.findItemById(itemId);
            String v = "数值".equals(it.getType())
                    ? String.format("%.1f", (it.getRefLow() + it.getRefHigh()) / 2) : "未见异常";
            doctorService.saveResult(rec.getId(), itemId, v, doctor(7));
        }
        assertNotNull(doctorService.deptSummary(rec.getId(), "内科", null));
        Map<String, Object> conclusion = doctorService.saveConclusion(rec.getId(), null, null, null, doctor(7));
        int reportId = (Integer) conclusion.get("reportId");
        doctorService.audit(rec.getId(), 1, true, "", doctor(7));
        doctorService.audit(rec.getId(), 2, true, "", doctor(7));
        doctorService.publish(rec.getId(), doctor(7));
        assertEquals(4, patientService.listReports(2026002).size());
        assertNotNull(patientService.reportDetail(2026002, reportId).get("details"));
        assertTrue(adminService.statistics().containsKey("abnormalRate"));
        assertFalse(adminService.operationLogs().isEmpty());
        assertTrue(aiService.chat(null, "guide", "如何预约体检？", 2026002).get("answer").toString().contains("预约流程"));
    }
}
