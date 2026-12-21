package com.neusoft.xixin.model;

/** 体检项目（需求 6.3 / check_item 表） */
public class CheckItem {

    /** 项目编号 */
    private int id;

    /** 项目编码 */
    private String code;

    /** 项目名称 */
    private String name;

    /** 所属科室 */
    private String dept;

    /** 结果类型：数值/文本/选择 */
    private String type;

    /** 计量单位 */
    private String unit;

    /** 参考范围文本 */
    private String refRange;

    /** 参考下限（数值型） */
    private Double refLow;

    /** 参考上限（数值型） */
    private Double refHigh;

    /** 单价（元） */
    private double price;

    /** 适用性别：男/女/不限 */
    private String genderLimit;

    /** 互斥组（同组项目不可同时选择，BR-04） */
    private String excludeGroup;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDept() { return dept; }
    public void setDept(String dept) { this.dept = dept; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getRefRange() { return refRange; }
    public void setRefRange(String refRange) { this.refRange = refRange; }

    public Double getRefLow() { return refLow; }
    public void setRefLow(Double refLow) { this.refLow = refLow; }

    public Double getRefHigh() { return refHigh; }
    public void setRefHigh(Double refHigh) { this.refHigh = refHigh; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getGenderLimit() { return genderLimit; }
    public void setGenderLimit(String genderLimit) { this.genderLimit = genderLimit; }

    public String getExcludeGroup() { return excludeGroup; }
    public void setExcludeGroup(String excludeGroup) { this.excludeGroup = excludeGroup; }

}
