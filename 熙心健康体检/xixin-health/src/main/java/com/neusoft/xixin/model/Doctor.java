package com.neusoft.xixin.model;

/** 医生/管理员账号（doctor 表） */
public class Doctor {

    /** 工号 */
    private int id;

    /** 登录账号 */
    private String username;

    /** 密码 */
    private String password;

    /** 姓名 */
    private String name;

    /** 角色：分科医生/总检医生/登记护士/系统管理员 */
    private String role;

    /** 所属科室 */
    private String dept;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getDept() { return dept; }
    public void setDept(String dept) { this.dept = dept; }

}
