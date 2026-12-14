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
    private static final String KEY_CAMPUS_NAME = "campus_name";
    private static final String KEY_WAKTU_MULAI = "default_waktu_mulai";
    private static final String KEY_WAKTU_SELESAI = "default_waktu_selesai";
    private static final String KEY_CANTEEN_SLOGAN = "canteen_slogan";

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

        if (JsonBody.isText(body, KEY_CAMPUS_NAME)) {
            String campusName = JsonBody.text(body, KEY_CAMPUS_NAME).trim();
            updates.put(KEY_CAMPUS_NAME, campusName.isEmpty()
                    ? "Institut Teknologi Del"
                    : campusName);
        }
        if (JsonBody.isText(body, KEY_WAKTU_MULAI)) {
            updates.put(KEY_WAKTU_MULAI, JsonBody.text(body, KEY_WAKTU_MULAI));
        }
        if (JsonBody.isText(body, KEY_WAKTU_SELESAI)) {
            updates.put(KEY_WAKTU_SELESAI, JsonBody.text(body, KEY_WAKTU_SELESAI));
        }
        if (JsonBody.isText(body, KEY_CANTEEN_SLOGAN)) {
            updates.put(KEY_CANTEEN_SLOGAN, JsonBody.text(body, KEY_CANTEEN_SLOGAN).trim());
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("settings", settingsRepository.setMany(updates));
        return response;
    }
}
