package com.neusoft.xixin.controller;

import com.neusoft.xixin.common.Result;
import com.neusoft.xixin.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** AI 健康助手：导检 guide / 报告解读 report / 健康咨询 health，含会话记忆与离线降级。 */
@RestController
@RequestMapping("/api/ai")
public class AiController extends BaseController {

    @Autowired private AiService aiService;

    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        return Result.success(aiService.status());
    }

    @PostMapping("/chat")
    public Result<Map<String, Object>> chat(HttpServletRequest req, @RequestBody Map<String, Object> body) {
        String role = str(body, "role");
        if (role == null) role = "guide";
        return Result.success(aiService.chat(str(body, "sessionId"), role,
                str(body, "message"), patient(req)));
    }

    @GetMapping("/history")
    public Result<List<String>> history(HttpServletRequest req,
            @RequestParam(required = false) String sessionId) {
        String sid = sessionId == null || sessionId.length() == 0 ? "s-" + patient(req) : sessionId;
        return Result.success(aiService.history(sid));
    }
}
