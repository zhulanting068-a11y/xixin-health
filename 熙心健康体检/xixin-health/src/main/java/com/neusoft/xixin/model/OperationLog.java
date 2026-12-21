package com.neusoft.xixin.model;

/** 操作日志（需求 5.4 安全与隐私 / FR-30） */
public class OperationLog {

    /** 日志编号 */
    private int id;

    /** 操作人 */
    private String operator;

    /** 操作类型 */
    private String action;

    /** 操作对象 */
    private String target;

    /** 详情 */
    private String detail;

    /** 时间 */
    private String time;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

}
