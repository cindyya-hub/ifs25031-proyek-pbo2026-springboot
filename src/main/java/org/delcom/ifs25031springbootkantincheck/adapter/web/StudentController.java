package org.delcom.ifs25031springbootkantincheck.adapter.web;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.framework.web.AuthContext;
import org.delcom.ifs25031springbootkantincheck.framework.web.JsonBody;
import org.delcom.ifs25031springbootkantincheck.framework.web.RequireRole;
import org.delcom.ifs25031springbootkantincheck.usecase.MenuUseCase;
import org.delcom.ifs25031springbootkantincheck.usecase.SelectionUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/student")
@RequireRole(UserRole.STUDENT)
public class StudentController {

    private static final String NO_STUDENT_PROFILE = "Profil mahasiswa belum terhubung.";

    private final SelectionUseCase selectionUseCase;
    private final MenuUseCase menuUseCase;

    public StudentController(SelectionUseCase selectionUseCase, MenuUseCase menuUseCase) {
        this.selectionUseCase = selectionUseCase;
        this.menuUseCase = menuUseCase;
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> overview(HttpServletRequest request) {
        var current = AuthContext.require(request);
        if (current.studentId() == null) {
            return error(NO_STUDENT_PROFILE);
        }

        var state = selectionUseCase.getStudentTodayAndHistory(current.studentId());
        var dailyMenus = menuUseCase.listDailyMenus(DomainDateUtils.getTodayWIB())
                .stream()
                .filter(menu -> menu.dailyStatus() == DailyMenuStatus.AKTIF)
                .toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("today", state.today());
        response.put("period", state.period());
        response.put("todaySelection", state.todaySelection());
        response.put("history", state.history());
        response.put("dailyMenus", dailyMenus);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/select")
    public ResponseEntity<Map<String, Object>> select(
            HttpServletRequest request,
            @RequestBody(required = false) JsonNode body
    ) {
        var current = AuthContext.require(request);
        if (current.studentId() == null) {
            return error(NO_STUDENT_PROFILE);
        }

        var selection = selectionUseCase.selectMenuForStudent(
                current.studentId(),
                JsonBody.longValue(body, "dailyMenuId"),
                JsonBody.textOrNull(body, "tanggal")
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("selection", selection);
        return ResponseEntity.ok(response);
    }

    private static ResponseEntity<Map<String, Object>> error(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", message);
        return ResponseEntity.status(400).body(body);
    }
}
