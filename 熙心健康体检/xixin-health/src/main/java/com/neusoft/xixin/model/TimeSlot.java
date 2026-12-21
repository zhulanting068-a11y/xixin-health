package com.neusoft.xixin.model;

/** 预约时段号源（calendar 接口） */
public class TimeSlot {

    /** 体检日期 */
    private String date;

    /** 时段文本 */
    private String time;

    /** 容量上限（BR-01，默认 5） */
    private int capacity;

    /** 已占用人数 */
    private int used;

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public int getUsed() { return used; }
    public void setUsed(int used) { this.used = used; }

}
