package com.neusoft.xixin.model;

/** 患者档案（需求 6.1 / users 表） */
public class Patient {

    /** 患者档案编号 */
    private int id;

    /** 姓名 */
    private String name;

    /** 身份证号，18 位唯一 */
    private String idCard;

    /** 性别：男 / 女，由身份证推算 */
    private String gender;

    /** 出生日期 */
    private String birthDate;

    /** 手机号 */
    private String phone;

    /** 微信用户标识 */
    private String openid;

    /** 所属主账号编号，家庭成员填写 */
    private Integer memberOf;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIdCard() { return idCard; }
    public void setIdCard(String idCard) { this.idCard = idCard; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getBirthDate() { return birthDate; }
    public void setBirthDate(String birthDate) { this.birthDate = birthDate; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getOpenid() { return openid; }
    public void setOpenid(String openid) { this.openid = openid; }

    public Integer getMemberOf() { return memberOf; }
    public void setMemberOf(Integer memberOf) { this.memberOf = memberOf; }

}
