package com.neusoft.xixin.model;

/** 危急值规则（BR-09 / FR-28） */
public class CriticalRule {

    /** 规则编号 */
    private int id;

    /** 项目/指标名称 */
    private String itemName;

    /** 危急低值 */
    private double low;

    /** 危急高值 */
    private double high;

    /** 提醒内容 */
    private String message;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public double getLow() { return low; }
    public void setLow(double low) { this.low = low; }

    public double getHigh() { return high; }
    public void setHigh(double high) { this.high = high; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

}
