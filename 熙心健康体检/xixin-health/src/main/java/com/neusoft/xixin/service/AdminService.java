package com.neusoft.xixin.service;

import com.neusoft.xixin.common.BizException;
import com.neusoft.xixin.model.*;
import com.neusoft.xixin.model.Package;
import com.neusoft.xixin.repository.DataStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/** 管理端（系统管理员）业务：FR-29 业务统计、FR-30 基础数据维护、账号权限与操作日志审计。 */
@Service
public class AdminService {

    @Autowired private DataStore store;

    public Map<String, Object> statistics() {
        int appointments = store.listAppointments().size();
        int waiting = 0, cancelled = 0;
        for (Appointment a : store.listAppointments()) {
            if ("待体检".equals(a.getStatus())) waiting++;
            if ("已取消".equals(a.getStatus())) cancelled++;
        }
        int records = store.listRecords().size();
        int published = 0;
        for (Report r : store.listReports()) if ("已发布".equals(r.getStatus())) published++;
        int resultCount = store.listResults().size(), abnormal = 0, critical = 0;
        for (ResultDetail d : store.listResults()) {
            if (!"正常".equals(d.getFlag())) abnormal++;
            if ("危急".equals(d.getFlag())) critical++;
        }
        Map<String, Integer> deptWork = new LinkedHashMap<String, Integer>();
        for (String dept : DataStore.depts()) deptWork.put(dept, 0);
        for (ResultDetail d : store.listResults()) {
            CheckItem it = store.findItemById(d.getItemId());
            if (it != null && deptWork.containsKey(it.getDept())) deptWork.put(it.getDept(), deptWork.get(it.getDept()) + 1);
        }
        Map<String, Integer> packageDist = new LinkedHashMap<String, Integer>();
        for (Appointment a : store.listAppointments()) {
            Package p = store.findPackageById(a.getPackageId());
            String n = p == null ? "其他" : p.getName();
            packageDist.put(n, packageDist.containsKey(n) ? packageDist.get(n) + 1 : 1);
        }
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("patients", store.listPatients().size());
        m.put("appointments", appointments);
        m.put("waitingAppointments", waiting);
        m.put("cancelledAppointments", cancelled);
        m.put("examRecords", records);
        m.put("publishedReports", published);
        m.put("resultCount", resultCount);
        m.put("abnormalCount", abnormal);
        m.put("criticalCount", critical);
        m.put("abnormalRate", resultCount == 0 ? "0.0" : String.format("%.1f", abnormal * 100.0 / resultCount));
        m.put("deptWorkload", deptWork);
        m.put("packageDistribution", packageDist);
        return m;
    }

    public Map<String, Object> baseData() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("packages", store.listPackages());
        m.put("items", store.listItems());
        m.put("criticalRules", store.listCriticalRules());
        List<Map<String, Object>> docs = new ArrayList<Map<String, Object>>();
        for (Doctor d : store.listDoctors()) {
            Map<String, Object> x = new LinkedHashMap<String, Object>();
            x.put("id", d.getId()); x.put("username", d.getUsername());
            x.put("name", d.getName()); x.put("role", d.getRole()); x.put("dept", d.getDept());
            docs.add(x);
        }
        m.put("doctors", docs);
        return m;
    }

    /** FR-30 基础数据维护：新增套餐。 */
    public Package addPackage(String name, String type, double price, String genderLimit, Doctor operator) {
        if (name == null || name.trim().length() == 0) throw new BizException("套餐名称不能为空");
        if (price <= 0) throw new BizException("套餐价格必须大于 0");
        Package p = new Package();
        p.setName(name.trim()); p.setType(type == null ? "常规" : type);
        p.setPrice(price);
        p.setGenderLimit(genderLimit == null ? "不限" : genderLimit);
        p.setAgeMin(16); p.setAgeMax(75);
        List<Integer> ids = new ArrayList<Integer>();
        for (int i = 1; i <= 10; i++) ids.add(i);
        p.setItemIds(ids);
        store.addPackage(p);
        store.log(operator.getName(), "维护基础数据", "套餐" + p.getId(), "新增套餐 " + name);
        return p;
    }

    public List<Map<String, Object>> accounts() {
        Map<String, List<String>> perm = new LinkedHashMap<String, List<String>>();
        perm.put("登记护士", Arrays.asList("到检登记", "待检与进度查询", "打印指引单"));
        perm.put("分科医生", Arrays.asList("待检与进度查询", "分科结果录入", "科室小结生成", "危急值提醒"));
        perm.put("总检医生", Arrays.asList("总检汇总", "总检结论与建议", "总检审核", "报告生成与发布", "报告撤销与修订"));
        perm.put("系统管理员", Arrays.asList("业务统计", "基础数据维护", "账号与权限", "操作日志与安全审计"));
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Doctor d : store.listDoctors()) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", d.getId()); m.put("username", d.getUsername());
            m.put("name", d.getName()); m.put("role", d.getRole()); m.put("dept", d.getDept());
            m.put("entry", "系统管理员".equals(d.getRole()) ? "管理端 admin.html" : "医生端 doctor.html");
            m.put("permissions", perm.get(d.getRole()));
            out.add(m);
        }
        return out;
    }

    public List<OperationLog> operationLogs() { return store.listLogs(); }
}
