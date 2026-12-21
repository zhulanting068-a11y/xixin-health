package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.model.Doctor;
import com.neusoft.xixin.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 控制器公共能力：统一令牌提取、三端鉴权与请求参数安全转换。 */
public abstract class BaseController {

    @Autowired protected AuthService auth;

    protected String token(HttpServletRequest req) {
        String t = req.getHeader("X-Token");
        if (t == null || t.trim().length() == 0) {
            String a = req.getHeader("Authorization");
            if (a != null && a.regionMatches(true, 0, "Bearer ", 0, 7)) {
                t = a.substring(7).trim();
            }
        }
        return t;
    }

    protected Doctor doctor(HttpServletRequest req) { return auth.requireDoctor(token(req)); }
    protected Doctor admin(HttpServletRequest req) { return auth.requireAdmin(token(req)); }
    protected int patient(HttpServletRequest req) { return auth.requirePatient(token(req)); }

    protected static String str(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object v = body.get(key);
        return v == null ? null : String.valueOf(v).trim();
    }

    protected static Integer integer(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object v = body.get(key);
        if (v == null) return null;
        if (v instanceof Number) return ((Number) v).intValue();
        try { return Integer.valueOf(String.valueOf(v).trim()); }
        catch (NumberFormatException e) { throw new BizException("参数 " + key + " 应为整数"); }
    }

    protected static Double decimal(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object v = body.get(key);
        if (v == null) return null;
        if (v instanceof Number) return ((Number) v).doubleValue();
        try { return Double.valueOf(String.valueOf(v).trim()); }
        catch (NumberFormatException e) { throw new BizException("参数 " + key + " 应为数字"); }
    }

    protected static boolean bool(Map<String, Object> body, String key, boolean defaultValue) {
        if (body == null || body.get(key) == null) return defaultValue;
        Object v = body.get(key);
        if (v instanceof Boolean) return (Boolean) v;
        return "true".equalsIgnoreCase(String.valueOf(v)) || "1".equals(String.valueOf(v));
    }

    @SuppressWarnings("unchecked")
    protected static List<Integer> intList(Map<String, Object> body, String key) {
        Object v = body == null ? null : body.get(key);
        List<Integer> out = new ArrayList<Integer>();
        if (v == null) return out;
        if (v instanceof List) {
            for (Object x : (List<Object>) v) {
                if (x instanceof Number) out.add(((Number) x).intValue());
                else if (x != null) out.add(Integer.valueOf(String.valueOf(x).trim()));
            }
            return out;
        }
        String s = String.valueOf(v).trim();
        if (s.length() == 0) return out;
        for (String p : s.split(",")) {
            if (p.trim().length() > 0) out.add(Integer.valueOf(p.trim()));
        }
        return out;
    }
}
