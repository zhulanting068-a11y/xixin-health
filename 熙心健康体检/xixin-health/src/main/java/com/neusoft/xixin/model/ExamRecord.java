package com.neusoft.xixin.model;

/** 体检记录（需求 6.5 / ci_report 表） */
public class ExamRecord {

    /** 体检号，形如 TJ20261217001 */
    private String id;

    /** 关联预约单号 */
    private int appointmentId;

    /** 患者档案编号 */
    private int patientId;

    /** 实际体检日期 */
    private String examDate;

    /** 待检/在检/待总检/待审核/已发布 */
    private String status;

    /** 各科室完成情况 */
    private java.util.Map<String,Integer> deptProgress;

    /** 登记时间 */
    private String createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public int getAppointmentId() { return appointmentId; }
    public void setAppointmentId(int appointmentId) { this.appointmentId = appointmentId; }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public String getExamDate() { return examDate; }
    public void setExamDate(String examDate) { this.examDate = examDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public java.util.Map<String,Integer> getDeptProgress() { return deptProgress; }
    public void setDeptProgress(java.util.Map<String,Integer> deptProgress) { this.deptProgress = deptProgress; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

}
