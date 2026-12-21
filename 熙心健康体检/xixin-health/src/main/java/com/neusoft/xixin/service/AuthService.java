package com.neusoft.xixin.service;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.model.Doctor;
import com.neusoft.xixin.model.Patient;
import com.neusoft.xixin.repository.DataStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 登录与鉴权：医生端、管理端、患者端三套独立令牌，互不串用。 */
@Service
public class AuthService {

    @Autowired private DataStore store;

    private String issue(String identity) {
        String token = UUID.randomUUID().toString().replace("-", "");
        store.putToken(token, identity);
        return token;
    }

    public Map<String, Object> doctorLogin(String username, String password) {
        Doctor d = store.findDoctorByUsername(username);
        if (d == null || !d.getPassword().equals(password)) {
            throw new BizException(401, "工号或密码错误，请检查后重试");
        }
        if ("系统管理员".equals(d.getRole())) {
            throw new BizException(403, "管理员账号请前往「系统管理端」登录");
        }
        store.log(d.getName(), "登录", "医生端", d.getRole() + " 登录成功");
        return buildDoctorResult(d, "doctor:" + d.getId());
    }

    public Map<String, Object> adminLogin(String username, String password) {
        Doctor d = store.findDoctorByUsername(username);
        if (d == null || !d.getPassword().equals(password)) {
            throw new BizException(401, "账号或密码错误，请检查后重试");
        }
        if (!"系统管理员".equals(d.getRole())) {
            throw new BizException(403, "仅系统管理员可登录管理端，医生账号请使用医生端入口");
        }
        store.log(d.getName(), "登录", "管理端", "管理员登录成功");
        return buildDoctorResult(d, "admin:" + d.getId());
    }

    private Map<String, Object> buildDoctorResult(Doctor d, String identity) {
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("token", issue(identity));
        m.put("doctorId", d.getId());
        m.put("username", d.getUsername());
        m.put("name", d.getName());
        m.put("role", d.getRole());
        m.put("dept", d.getDept());
        return m;
    }

    /**
     * 患者端「微信授权登录」：课程《微信登录功能实现.md》的核心三步
     * wx.login() -> code -> 后端换 openid -> 查/建用户 -> 返回 userid。
     * 本机演示环境无真实 AppSecret，按 patientId 或 code 映射为已建档患者，
     * 保持与线上流程一致的接口契约（POST /api/auth/patient/login { code }）。
     */
    public Map<String, Object> patientLogin(String code, Integer patientId) {
        Patient p = null;
        if (patientId != null) p = store.findPatientById(patientId);
        if (p == null && code != null && code.startsWith("wx_")) {
            for (Patient x : store.listPatients()) {
                if (code.equals(x.getOpenid())) { p = x; break; }
            }
        }
        if (p == null) {
            // 首次微信登录：按 openid 建档（对应资料中的 wx_ 临时 ID 逻辑）
            p = new Patient();
            p.setId(2026100 + store.listPatients().size());
            p.setName("微信用户");
            p.setGender("男");
            p.setPhone("");
            p.setIdCard("");
            p.setOpenid(code == null ? ("wx_new_" + System.currentTimeMillis()) : code);
            p.setBirthDate("1990-01-01");
            store.addPatient(p);
        }
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("token", issue("patient:" + p.getId()));
        m.put("patientId", p.getId());
        m.put("userid", String.valueOf(p.getId()));
        m.put("realname", p.getName());
        m.put("gender", p.getGender());
        m.put("phone", p.getPhone());
        m.put("openid", p.getOpenid());
        m.put("isNewUser", p.getIdCard() == null || p.getIdCard().length() != 18);
        store.log(p.getName(), "登录", "患者端", "患者端登录");
        return m;
    }

    public Doctor requireDoctor(String token) {
        String id = store.getTokenIdentity(token);
        if (id == null || !id.startsWith("doctor:")) {
            throw new BizException(401, "登录已失效，请重新登录医生端");
        }
        Doctor d = store.findDoctorById(Integer.parseInt(id.substring(7)));
        if (d == null) throw new BizException(401, "账号不存在，请重新登录");
        return d;
    }

    public Doctor requireAdmin(String token) {
        String id = store.getTokenIdentity(token);
        if (id == null || !id.startsWith("admin:")) {
            throw new BizException(401, "登录已失效，请重新登录管理端");
        }
        Doctor d = store.findDoctorById(Integer.parseInt(id.substring(6)));
        if (d == null || !"系统管理员".equals(d.getRole())) {
            throw new BizException(403, "无管理端权限");
        }
        return d;
    }

    public int requirePatient(String token) {
        String id = store.getTokenIdentity(token);
        if (id == null || !id.startsWith("patient:")) {
            throw new BizException(401, "请先完成微信授权登录");
        }
        return Integer.parseInt(id.substring(8));
    }

    public Map<String, Object> me(String token) {
        String id = store.getTokenIdentity(token);
        if (id == null) throw new BizException(401, "未登录或登录已失效");
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("identity", id);
        if (id.startsWith("doctor:") || id.startsWith("admin:")) {
            Doctor d = store.findDoctorById(Integer.parseInt(id.substring(id.indexOf(':') + 1)));
            if (d != null) { m.put("name", d.getName()); m.put("role", d.getRole()); m.put("username", d.getUsername()); }
        } else {
            Patient p = store.findPatientById(Integer.parseInt(id.substring(8)));
            if (p != null) { m.put("name", p.getName()); m.put("patientId", p.getId()); }
        }
        return m;
    }

    public void logout(String token) { store.removeToken(token); }
}
