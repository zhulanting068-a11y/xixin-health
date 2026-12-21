package com.neusoft.xixin.service;

import com.neusoft.xixin.model.Patient;
import com.neusoft.xixin.repository.DataStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * AI 健康助手：优先调用 DeepSeek；未配置密钥或网络不可用时自动降级为本地规则引擎，
 * 保证离线演示可用（课程 DeepSeek 整合 SpringBoot 开发 / AI 角色设定）。
 * 三种角色：导检(guide)、报告解读(report)、健康咨询(health)。
 */
@Service
public class AiService {

    @Autowired private DataStore store;

    @Value("${xixin.ai.api-key:}") private String apiKey;
    @Value("${xixin.ai.base-url:https://api.deepseek.com/v1}") private String baseUrl;
    @Value("${xixin.ai.model:deepseek-chat}") private String model;

    private final Map<String, List<String>> sessions = new LinkedHashMap<String, List<String>>();

    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        boolean remote = apiKey != null && apiKey.trim().length() > 0;
        m.put("remoteEnabled", remote);
        m.put("mode", remote ? "DeepSeek " + model : "本地规则引擎（离线可用）");
        m.put("roles", Arrays.asList("guide", "report", "health"));
        return m;
    }

    public Map<String, Object> chat(String sessionId, String role, String message, int patientId) {
        if (message == null || message.trim().length() == 0) {
            throw new IllegalArgumentException("问题不能为空");
        }
        if (sessionId == null || sessionId.length() == 0) sessionId = "s-" + patientId;
        List<String> history = sessions.get(sessionId);
        if (history == null) { history = new ArrayList<String>(); sessions.put(sessionId, history); }
        history.add("用户：" + message.trim());

        String answer;
        String mode;
        if (apiKey != null && apiKey.trim().length() > 0) {
            String remote = callDeepSeek(role, message.trim(), patientId, history);
            if (remote != null) { answer = remote; mode = "DeepSeek " + model; }
            else { answer = localAnswer(role, message.trim(), patientId); mode = "本地规则引擎（远程调用失败已降级）"; }
        } else {
            answer = localAnswer(role, message.trim(), patientId);
            mode = "本地规则引擎（离线可用）";
        }
        history.add("助手：" + answer);
        if (history.size() > 20) history.subList(0, history.size() - 20).clear();
        store.log("患者" + patientId, "AI 咨询", role, message.trim());
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("sessionId", sessionId); m.put("role", role);
        m.put("answer", answer); m.put("mode", mode);
        return m;
    }

    public List<String> history(String sessionId) {
        List<String> h = sessions.get(sessionId);
        return h == null ? new ArrayList<String>() : new ArrayList<String>(h);
    }

    private String localAnswer(String role, String q, int patientId) {
        Patient p = store.findPatientById(patientId);
        String name = p == null ? "您好" : p.getName();
        String prefix = name + "，";
        if (q.contains("预约") || q.contains("怎么约") || q.contains("如何约")) {
            return prefix + "预约流程：① 微信授权登录并完成实名建档；② 在「套餐」中按性别与年龄筛选；③ 选择体检日期与时段（每时段 5 人）；④ 确认加项与总价后提交。注意同一天只能有一个有效预约，体检日期当日 00:00 前可免费取消或改约一次。";
        }
        if (q.contains("报告") && (q.contains("什么时候") || q.contains("多久") || q.contains("出"))) {
            return "报告在全部项目录入结果、总检初审与终审通过后发布，通常体检结束后 1~3 个工作日可在「报告」页查看，并支持 PDF 下载与历史对比。发布后会推送微信订阅消息提醒。";
        }
        if (q.contains("空腹") || q.contains("准备") || q.contains("注意")) {
            return "体检前准备：① 体检前一日 22:00 后禁食，可少量饮水；② 前一天避免饮酒、剧烈运动与高脂饮食；③ 抽血、腹部超声需空腹，建议上午时段；④ 携带身份证与预约单号；⑤ 女性请避开生理期做妇科项目。";
        }
        if (q.contains("偏高") || q.contains("偏低") || q.contains("异常") || q.contains("解读")) {
            return "结果解读：数值高于参考范围上限标记「偏高」，低于下限标记「偏低」，命中危急值规则会标记「危急」并提醒医生。单次轻度异常不必过度紧张，建议结合临床复查；可在「报告」页用历史对比查看同一指标最近 5 次的变化趋势，具体诊疗请以医生意见为准。";
        }
        if (q.contains("套餐") || q.contains("价格") || q.contains("选")) {
            return "目前提供 12 个体检套餐（入职、常规、深度、专项四类），部分套餐按性别限制：编号 3 的倍数限女性，除以 3 余 1 限男性。可在套餐页按性别、年龄与价格筛选，并在详情页添加加项，系统会实时计算总价并校验项目互斥。";
        }
        if (q.contains("取消") || q.contains("改约")) {
            return "体检日期当日 00:00 之前可在「我的预约」中取消或改约；取消立即释放号源，每张预约单仅允许改约一次。已过时限请联系体检中心前台处理。";
        }
        if ("report".equals(role)) {
            return "我是报告解读助手。您可以问我「报告什么时候出」「这个指标偏高怎么办」「怎么查看历史对比」。需要具体数值解读时，请先在「报告」页打开对应报告，我只会给健康知识说明，不替代医生诊断。";
        }
        if ("health".equals(role)) {
            return "我是健康咨询助手。一般建议：均衡饮食、每周 150 分钟中等强度运动、规律作息、戒烟限酒，并按医嘱定期复查。如出现持续不适请及时就医，本助手不提供诊断与处方。";
        }
        return prefix + "我是熙心健康体检的导检助手，可以回答：如何预约体检、体检前准备、套餐怎么选、报告什么时候出、指标异常怎么看、如何取消或改约。您也可以切换到「报告解读」或「健康咨询」角色提问。";
    }

    private String callDeepSeek(String role, String q, int patientId, List<String> history) {
        HttpURLConnection conn = null;
        try {
            String rolePrompt = "guide".equals(role) ? "你是体检中心的导检助手，回答简洁、准确，不提供诊断。"
                    : "report".equals(role) ? "你是体检报告解读助手，只做健康知识说明，明确不替代医生诊断。"
                    : "你是健康咨询助手，给出通用健康建议，不给处方。";
            StringBuilder sb = new StringBuilder();
            sb.append("{\"model\":\"").append(model).append("\",\"messages\":[");
            sb.append("{\"role\":\"system\",\"content\":\"").append(esc(rolePrompt)).append("\"},");
            int from = Math.max(0, history.size() - 6);
            for (int i = from; i < history.size() - 1; i++) {
                String h = history.get(i);
                String r = h.startsWith("用户：") ? "user" : "assistant";
                sb.append("{\"role\":\"").append(r).append("\",\"content\":\"")
                  .append(esc(h.substring(h.indexOf('：') + 1))).append("\"},");
            }
            sb.append("{\"role\":\"user\",\"content\":\"").append(esc(q)).append("\"}");
            sb.append("],\"temperature\":0.7}");
            URL url = new URL(baseUrl + "/chat/completions");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(15000);
            conn.setDoOutput(true);
            OutputStream os = conn.getOutputStream();
            os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            os.flush(); os.close();
            if (conn.getResponseCode() != 200) return null;
            String body = readAll(conn.getInputStream());
            String marker = "\"content\":\"";
            int i = body.indexOf(marker);
            if (i < 0) return null;
            int start = i + marker.length();
            int end = body.indexOf("\"", start);
            if (end < 0) return null;
            return unescape(body.substring(start, end));
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    private String unescape(String s) {
        return s.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\");
    }
}
