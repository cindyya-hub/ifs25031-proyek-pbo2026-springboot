package org.delcom.ifs25031springbootkantincheck.adapter.web;

import org.delcom.ifs25031springbootkantincheck.domain.entity.UserRole;
import org.delcom.ifs25031springbootkantincheck.domain.repository.SystemSettingsRepository;
import org.delcom.ifs25031springbootkantincheck.framework.web.JsonBody;
import org.delcom.ifs25031springbootkantincheck.framework.web.RequireRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SystemSettingsRepository settingsRepository;

    public SettingsController(SystemSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    @GetMapping
    public Map<String, Object> getSettings() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("settings", settingsRepository.getAll());
        return response;
    }

    @RequireRole(UserRole.ADMIN)
    @PutMapping
    public Map<String, Object> updateSettings(
            @RequestBody(required = false) JsonNode body
    ) {
        Map<String, String> updates = new LinkedHashMap<>();

        if (JsonBody.isText(body, "campus_name")) {
            String campusName = JsonBody.text(body, "campus_name").trim();
            updates.put("campus_name", campusName.isEmpty()
                    ? "Institut Teknologi Del"
                    : campusName);
        }
        if (JsonBody.isText(body, "default_waktu_mulai")) {
            updates.put("default_waktu_mulai", JsonBody.text(body, "default_waktu_mulai"));
        }
        if (JsonBody.isText(body, "default_waktu_selesai")) {
            updates.put("default_waktu_selesai", JsonBody.text(body, "default_waktu_selesai"));
        }
        if (JsonBody.isText(body, "canteen_slogan")) {
            updates.put("canteen_slogan", JsonBody.text(body, "canteen_slogan").trim());
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("settings", settingsRepository.setMany(updates));
        return response;
    }
}
