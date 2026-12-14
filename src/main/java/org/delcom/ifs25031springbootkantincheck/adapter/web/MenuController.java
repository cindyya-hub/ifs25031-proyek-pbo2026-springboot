package org.delcom.ifs25031springbootkantincheck.adapter.web;

import org.delcom.ifs25031springbootkantincheck.domain.DomainDateUtils;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.MenuEntity;
import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.framework.web.JsonBody;
import org.delcom.ifs25031springbootkantincheck.framework.web.RequireRole;
import org.delcom.ifs25031springbootkantincheck.usecase.MenuUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MenuController {
    private static final String FIELD_STATUS_KETERSEDIAAN = "statusKetersediaan";

    private final MenuUseCase menuUseCase;

    public MenuController(MenuUseCase menuUseCase) {
        this.menuUseCase = menuUseCase;
    }

    @GetMapping("/menus")
    public Map<String, Object> listMenus() {
        List<MenuEntity> menus = menuUseCase.listAllMenus();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("menus", menus);
        return response;
    }

    @GetMapping("/daily-menus")
    public Map<String, Object> listDailyMenus(
            @RequestParam(value = "tanggal", required = false) String tanggal
    ) {
        String targetDate = tanggal == null ? DomainDateUtils.getTodayWIB() : tanggal;
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("tanggal", targetDate);
        response.put("dailyMenus", menuUseCase.listDailyMenus(targetDate));
        return response;
    }

    @RequireRole(UserRole.ADMIN)
    @PostMapping("/menus")
    public ResponseEntity<Map<String, Object>> createMenu(
            @RequestBody(required = false) JsonNode body
    ) {
        Integer harga = JsonBody.integerOrNull(body, "harga");
        String assignToDate = JsonBody.textOrNull(body, "assignToDate");
        if (assignToDate == null) {
            assignToDate = DomainDateUtils.getTodayWIB();
        }

        MenuEntity menu = menuUseCase.createMenu(
                JsonBody.text(body, "namaMenu"),
                JsonBody.text(body, "deskripsi"),
                JsonBody.text(body, "kategori"),
                harga,
                JsonBody.textOrNull(body, "foto"),
                JsonBody.text(body, FIELD_STATUS_KETERSEDIAAN).equals("HABIS")
                        ? AvailabilityStatus.HABIS
                        : AvailabilityStatus.TERSEDIA,
                assignToDate
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("menu", menu);
        return ResponseEntity.status(201).body(response);
    }

    @RequireRole(UserRole.ADMIN)
    @PutMapping("/menus/{id}")
    public Map<String, Object> updateMenu(
            @PathVariable("id") long id,
            @RequestBody(required = false) JsonNode body
    ) {
        MenuEntity menu = menuUseCase.updateMenu(
                id,
                JsonBody.textOrNull(body, "namaMenu"),
                JsonBody.textOrNull(body, "deskripsi"),
                JsonBody.textOrNull(body, "kategori"),
                JsonBody.integerOrNull(body, "harga"),
                JsonBody.textOrNull(body, "foto"),
                parseAvailabilityOrNull(body)
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("menu", menu);
        return response;
    }

    @RequireRole(UserRole.ADMIN)
    @DeleteMapping("/menus/{id}")
    public Map<String, Object> deleteMenu(@PathVariable("id") long id) {
        menuUseCase.deleteMenu(id);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("deleted", true);
        return response;
    }

    @RequireRole(UserRole.ADMIN)
    @PutMapping("/daily-menus/status")
    public Map<String, Object> updateDailyMenuStatus(
            @RequestBody(required = false) JsonNode body
    ) {
        String tanggal = JsonBody.textOrNull(body, "tanggal");
        menuUseCase.setDailyMenuStatus(
                JsonBody.longValue(body, "menuId"),
                tanggal == null ? DomainDateUtils.getTodayWIB() : tanggal,
                JsonBody.text(body, "status").equals("NONAKTIF")
                        ? DailyMenuStatus.NONAKTIF
                        : DailyMenuStatus.AKTIF
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("updated", true);
        return response;
    }

    private static AvailabilityStatus parseAvailabilityOrNull(JsonNode body) {
        if (!JsonBody.has(body, FIELD_STATUS_KETERSEDIAAN)) {
            return null;
        }
        return "HABIS".equals(JsonBody.text(body, FIELD_STATUS_KETERSEDIAAN))
                ? AvailabilityStatus.HABIS
                : AvailabilityStatus.TERSEDIA;
    }
}
