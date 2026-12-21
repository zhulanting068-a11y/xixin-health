package com.neusoft.xixin.model;

/**
 * 体检预约支付单。
 * 对接微信支付（JSAPI 小程序支付）与线下支付两种渠道，模拟课程所需的"预约支付"闭环。
 * 状态：待支付 / 已支付 / 已退款 / 已取消。
 */
public class Payment {

    /** 支付单号 */
    private int id;

    /** 关联预约单号 */
    private int appointmentId;

    /** 患者档案编号 */
    private int patientId;

    /** 支付金额（元） */
    private double amount;

    /** 支付方式：微信支付 / 线下支付 */
    private String method;

    /** 状态：待支付 / 已支付 / 已退款 / 已取消 */
    private String status;

    /** 商户订单号（模拟 out_trade_no） */
    private String outTradeNo;

    /** 微信支付交易单号（模拟 transaction_id） */
    private String transactionId;

    /** 创建时间 */
    private String createdAt;

    /** 支付完成时间 */
    private String paidAt;

    /** 退款时间 */
    private String refundedAt;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getAppointmentId() { return appointmentId; }
    public void setAppointmentId(int appointmentId) { this.appointmentId = appointmentId; }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOutTradeNo() { return outTradeNo; }
    public void setOutTradeNo(String outTradeNo) { this.outTradeNo = outTradeNo; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getPaidAt() { return paidAt; }
    public void setPaidAt(String paidAt) { this.paidAt = paidAt; }

    public String getRefundedAt() { return refundedAt; }
    public void setRefundedAt(String refundedAt) { this.refundedAt = refundedAt; }

}
