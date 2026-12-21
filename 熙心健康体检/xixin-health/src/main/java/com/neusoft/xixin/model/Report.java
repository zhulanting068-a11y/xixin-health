package com.neusoft.xixin.model;

/** 体检报告（需求 6.7 / overall_result 表） */
public class Report {

    /** 报告编号 */
    private int id;

    /** 体检号 */
    private String recordId;

    /** 患者档案编号 */
    private int patientId;

    /** 总检综述 */
    private String summary;

    /** 体检结论 */
    private String conclusion;

    /** 健康建议 */
    private String advice;

    /** 版本号，撤销重审后加 1 */
    private int version;

    /** 草稿/待审核/已发布/已撤销 */
    private String status;

    /** 审核医生工号 */
    private Integer auditDoctorId;

    /** 审核通过时间 */
    private String auditTime;

    /** 发布时间 */
    private String publishTime;

    /** 打印次数（FR-26） */
    private int printCount;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getRecordId() { return recordId; }
    public void setRecordId(String recordId) { this.recordId = recordId; }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getConclusion() { return conclusion; }
    public void setConclusion(String conclusion) { this.conclusion = conclusion; }

    public String getAdvice() { return advice; }
    public void setAdvice(String advice) { this.advice = advice; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getAuditDoctorId() { return auditDoctorId; }
    public void setAuditDoctorId(Integer auditDoctorId) { this.auditDoctorId = auditDoctorId; }

    public String getAuditTime() { return auditTime; }
    public void setAuditTime(String auditTime) { this.auditTime = auditTime; }

    public String getPublishTime() { return publishTime; }
    public void setPublishTime(String publishTime) { this.publishTime = publishTime; }

    public int getPrintCount() { return printCount; }
    public void setPrintCount(int printCount) { this.printCount = printCount; }

}
