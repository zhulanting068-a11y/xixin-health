package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.common.Result;
import com.neusoft.xixin.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 支付接口：对接新文档"预约支付"闭环，模拟微信支付 JSAPI 下单/支付/退款。
 * 主接口 /api/payment/*；课程别名 /pay/*（LegacyController 风格，同一 Service）。
 */
@RestController
public class PaymentController extends BaseController {

    @Autowired private PaymentService paymentService;

    /** 根据预约单创建/获取支付单（幂等）。 */
    @PostMapping({"/api/payment/create", "/pay/create"})
    public Result<Map<String, Object>> create(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        int me = patient(req);
        Integer appointmentId = integer(body, "appointmentId");
        if (appointmentId == null) throw new BizException("请选择预约单");
        return Result.success(paymentService.detail(me,
                paymentService.createForAppointment(appointmentId, me).getId(), me));
    }

    /** 模拟支付：微信支付 / 线下支付。 */
    @PostMapping({"/api/payment/pay", "/pay/confirm"})
    public Result<Map<String, Object>> pay(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        int me = patient(req);
        Integer paymentId = integer(body, "paymentId");
        if (paymentId == null) throw new BizException("请提供支付单号");
        String method = str(body, "method");
        return Result.success(paymentService.toMap(paymentService.pay(me, paymentId, method)));
    }

    /** 支付单详情（BR-07 本人或授权家属）。 */
    @GetMapping({"/api/payment/{id}", "/pay/detail/{id}"})
    public Result<Map<String, Object>> detail(HttpServletRequest req, @PathVariable int id) {
        return Result.success(paymentService.detail(patient(req), id, null));
    }

    /** 我的支付记录。 */
    @GetMapping({"/api/payment/list", "/pay/list"})
    public Result<List<Map<String, Object>>> list(HttpServletRequest req,
            @RequestParam(required = false) String status) {
        return Result.success(paymentService.listByPatient(patient(req), status));
    }

    /** 医生端缴费状态核对（到检前确认，含课程别名）。 */
    @GetMapping({"/api/doctor/payments", "/doctor/payments"})
    public Result<List<Map<String, Object>>> doctorPayments(HttpServletRequest req,
            @RequestParam(required = false) String status) {
        doctor(req);
        return Result.success(paymentService.listAll(status));
    }
}
