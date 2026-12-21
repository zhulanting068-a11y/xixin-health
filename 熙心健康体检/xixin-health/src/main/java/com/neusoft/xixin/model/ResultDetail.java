package com.neusoft.xixin.model;

/** 检查结果明细（需求 6.6 / ci_detailed_report 表） */
public class ResultDetail {

    /** 体检号 */
    private String recordId;

    /** 项目编号 */
    private int itemId;

    /** 结果值 */
    private String value;

    /** 异常标识：正常/偏高/偏低/危急 */
    private String flag;

    /** 录入医生工号 */
    private int doctorId;

    /** 录入时间 */
    private String checkedAt;

    /** 科室小结 */
    private String deptSummary;

    public String getRecordId() { return recordId; }
    public void setRecordId(String recordId) { this.recordId = recordId; }

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public String getFlag() { return flag; }
    public void setFlag(String flag) { this.flag = flag; }

    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }

    public String getCheckedAt() { return checkedAt; }
    public void setCheckedAt(String checkedAt) { this.checkedAt = checkedAt; }

    public String getDeptSummary() { return deptSummary; }
    public void setDeptSummary(String deptSummary) { this.deptSummary = deptSummary; }

}
