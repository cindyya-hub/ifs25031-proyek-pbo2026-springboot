package org.delcom.ifs25031springbootkantincheck.domain.repository;

import java.util.Map;

public interface SystemSettingsRepository {

    Map<String, String> getAll();

    Map<String, String> setMany(Map<String, String> entries);
}
