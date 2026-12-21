package com.neusoft.xixin.service;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.model.Appointment;
import com.neusoft.xixin.model.Patient;
import com.neusoft.xixin.model.Payment;
import com.neusoft.xixin.repository.DataStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 支付业务（对接新文档的"预约支付"闭环）。
 * 模拟微信支付 JSAPI 的下单->支付->回调流程，同时支持线下支付；
 * 与预约联动：提交预约即生成待支付单，支付完成方可到检，取消预约自动退款。
 * 说明：本演示不接真实微信支付网关，outTradeNo/transactionId 为模拟值，
 * 生产环境替换为微信支付 SDK 调用即可（微信支付集成属需求 FR-31 外部系统）。
 */
@Service
public class PaymentService {

    @Autowired private DataStore store;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 提交预约后自动创建待支付单（幂等：已有则复用）。expectPatient 非空时校验归属。 */
    public Payment createForAppointment(int appointmentId, Integer expectPatient) {
        Payment exist = store.findPaymentByAppointment(appointmentId);
        Appointment a = store.findAppointmentById(appointmentId);
        if (a == null) throw new BizException(404, "预约单不存在");
        if (expectPatient != null && a.getPatientId() != expectPatient) {
            throw new BizException(403, "无权为他人预约单创建支付");
        }
        if (exist != null) return exist;
        Payment p = new Payment();
        p.setAppointmentId(a.getId());
        p.setPatientId(a.getPatientId());
        p.setAmount(a.getTotalPrice());
        p.setMethod("微信支付");
        p.setStatus("待支付");
        p.setOutTradeNo(String.format("XX%012d", 70000 + appointmentId));
        p.setCreatedAt(LocalDateTime.now().format(DT));
        store.addPayment(p);
        store.log("患者" + a.getPatientId(), "创建支付单", "支付单" + p.getId(),
                "预约单" + appointmentId + " 应付 ￥" + p.getAmount());
        return p;
    }

    /** 模拟微信/线下支付：待支付 -> 已支付，生成模拟交易单号。 */
    public Payment pay(int patientId, int paymentId, String method) {
        Payment p = store.findPaymentById(paymentId);
        if (p == null) throw new BizException(404, "支付单不存在");
        if (p.getPatientId() != patientId) throw new BizException(403, "无权操作他人支付单");
        if (!"待支付".equals(p.getStatus())) {
            throw new BizException("支付单当前状态为「" + p.getStatus() + "」，无法重复支付");
        }
        String m = (method == null || method.trim().length() == 0) ? "微信支付" : method;
        p.setMethod(m);
        p.setStatus("已支付");
        p.setPaidAt(LocalDateTime.now().format(DT));
        p.setTransactionId("WX" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        store.log("患者" + patientId, "支付完成", "支付单" + p.getId(),
                m + " ￥" + p.getAmount() + " 交易号 " + p.getTransactionId());
        return p;
    }

    /** 取消预约联动退款：已支付 -> 已退款；待支付 -> 已取消。 */
    public void refundForAppointment(int appointmentId, String reason) {
        Payment p = store.findPaymentByAppointment(appointmentId);
        if (p == null) return;
        String old = p.getStatus();
        if ("已支付".equals(old)) {
            p.setStatus("已退款");
            p.setRefundedAt(LocalDateTime.now().format(DT));
        } else if ("待支付".equals(old)) {
            p.setStatus("已取消");
        } else {
            return;
        }
        store.log("系统", "支付退款", "支付单" + p.getId(),
                "原状态 " + old + " -> " + p.getStatus() + (reason == null ? "" : "，原因：" + reason));
    }

    /** 支付单详情（BR-07 权限：仅本人或其授权家庭成员）。 */
    public Map<String, Object> detail(int me, int paymentId, Integer requestedPatient) {
        Payment p = store.findPaymentById(paymentId);
        if (p == null) throw new BizException(404, "支付单不存在");
        int owner = p.getPatientId();
        if (owner != me) {
            Patient member = store.findPatientById(owner);
            if (member == null || member.getMemberOf() == null || member.getMemberOf() != me) {
                throw new BizException(403, "无权查看他人支付单");
            }
        }
        return toMap(p);
    }

    /** 患者支付记录列表。 */
    public List<Map<String, Object>> listByPatient(int patientId, String status) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Payment p : store.listPayments()) {
            if (p.getPatientId() != patientId) continue;
            if (status != null && status.length() > 0 && !status.equals(p.getStatus())) continue;
            out.add(toMap(p));
        }
        return out;
    }

    /** 医生端：待支付/已支付概览，供到检前核对缴费状态。 */
    public List<Map<String, Object>> listAll(String status) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Payment p : store.listPayments()) {
            if (status != null && status.length() > 0 && !status.equals(p.getStatus())) continue;
            out.add(toMap(p));
        }
        return out;
    }

    /** 校验预约是否已支付（到检前置条件）。 */
    public boolean isPaid(int appointmentId) {
        Payment p = store.findPaymentByAppointment(appointmentId);
        return p != null && "已支付".equals(p.getStatus());
    }

    public Map<String, Object> toMap(Payment p) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", p.getId());
        m.put("appointmentId", p.getAppointmentId());
        m.put("patientId", p.getPatientId());
        m.put("amount", p.getAmount());
        m.put("method", p.getMethod());
        m.put("status", p.getStatus());
        m.put("outTradeNo", p.getOutTradeNo());
        m.put("transactionId", p.getTransactionId());
        m.put("createdAt", p.getCreatedAt());
        m.put("paidAt", p.getPaidAt());
        m.put("refundedAt", p.getRefundedAt());
        Appointment a = store.findAppointmentById(p.getAppointmentId());
        m.put("examDate", a == null ? null : a.getExamDate());
        m.put("timeSlot", a == null ? null : a.getTimeSlot());
        return m;
    }
}
