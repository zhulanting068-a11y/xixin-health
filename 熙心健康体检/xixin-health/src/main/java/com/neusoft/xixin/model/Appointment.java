package com.neusoft.xixin.model;

/** 体检预约单（需求 6.4 / orders 表） */
public class Appointment {

    /** 预约单号 */
    private int id;

    /** 患者档案编号 */
    private int patientId;

    /** 套餐编号 */
    private int packageId;

    /** 加项编号 */
    private java.util.List<Integer> extraItemIds;

    /** 体检日期 yyyy-MM-dd */
    private String examDate;

    /** 预约时段 */
    private String timeSlot;

    /** 状态：待体检/已完成/已取消 */
    private String status;

    /** 提交时间 */
    private String createdAt;

    /** 已改约次数（BR-05 限一次） */
    private int rescheduleCount;

    /** 总价（套餐 + 加项） */
    private double totalPrice;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public int getPackageId() { return packageId; }
    public void setPackageId(int packageId) { this.packageId = packageId; }

    public java.util.List<Integer> getExtraItemIds() { return extraItemIds; }
    public void setExtraItemIds(java.util.List<Integer> extraItemIds) { this.extraItemIds = extraItemIds; }

    public String getExamDate() { return examDate; }
    public void setExamDate(String examDate) { this.examDate = examDate; }

    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public int getRescheduleCount() { return rescheduleCount; }
    public void setRescheduleCount(int rescheduleCount) { this.rescheduleCount = rescheduleCount; }

    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }

}
