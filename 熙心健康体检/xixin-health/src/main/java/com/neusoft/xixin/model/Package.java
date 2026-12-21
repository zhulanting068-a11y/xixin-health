package com.neusoft.xixin.model;

/** 体检套餐（需求 6.2 / setmeal 表） */
public class Package {

    /** 套餐编号 */
    private int id;

    /** 套餐名称 */
    private String name;

    /** 适用性别：男/女/不限 */
    private String genderLimit;

    /** 适用年龄下限 */
    private int ageMin;

    /** 适用年龄上限 */
    private int ageMax;

    /** 套餐价格（元） */
    private double price;

    /** 套餐类型：入职/常规/深度/专项 */
    private String type;

    /** 包含的检查项目编号 */
    private java.util.List<Integer> itemIds;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGenderLimit() { return genderLimit; }
    public void setGenderLimit(String genderLimit) { this.genderLimit = genderLimit; }

    public int getAgeMin() { return ageMin; }
    public void setAgeMin(int ageMin) { this.ageMin = ageMin; }

    public int getAgeMax() { return ageMax; }
    public void setAgeMax(int ageMax) { this.ageMax = ageMax; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public java.util.List<Integer> getItemIds() { return itemIds; }
    public void setItemIds(java.util.List<Integer> itemIds) { this.itemIds = itemIds; }

}
