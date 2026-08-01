package com.example.dish.gateway.controller;

import com.example.dish.control.memory.user.model.*;
import com.example.dish.control.memory.user.service.UserMemoryService;
import com.example.dish.gateway.memory.SubjectIdentitySupport;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.example.dish.gateway.config.TraceIdFilter.TRACE_HEADER;

/** 用户记忆 HTTP 门面，只暴露显式 profile 管理和整体删除。 */
@RestController
@RequestMapping("/api/memory/user")
public class UserMemoryController {
    @DubboReference(timeout = 5000, retries = 0, check = false)
    private UserMemoryService service;

    @GetMapping("/profile")
    public UserProfileResult profile(HttpServletRequest http) {
        return service.getProfile(new UserProfileQuery(store(http), subject(http), trace(http)));
    }

    @PutMapping("/profile")
    public UserProfileResult upsert(@RequestBody ProfileRequest request, HttpServletRequest http) {
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请求体不能为空");
        return service.upsertProfile(new UserProfileUpsertRequest(store(http), subject(http), request.sessionId(),
                request.preferences(), request.expectedVersion(), trace(http)));
    }

    @DeleteMapping
    public UserMemoryDeleteResult delete(HttpServletRequest http) {
        return service.deleteUserMemory(new UserMemoryDeleteRequest(store(http), subject(http), trace(http)));
    }

    private String store(HttpServletRequest http) {
        String value = http.getHeader("X-Store-Id");
        if (value == null || value.isBlank() || value.length() > 128) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "X-Store-Id 非法");
        return value;
    }
    private String subject(HttpServletRequest http) {
        String value = http.getHeader("X-Subject-Id");
        if (!SubjectIdentitySupport.isValid(value)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "X-Subject-Id 非法");
        return value;
    }
    private String trace(HttpServletRequest http) {
        String value = http.getHeader(TRACE_HEADER);
        return value == null || value.isBlank() ? "TRC-GW-" + UUID.randomUUID().toString().substring(0, 8) : value;
    }

    public record ProfileRequest(String sessionId, Map<String, List<String>> preferences,
                                 long expectedVersion) { }
}
