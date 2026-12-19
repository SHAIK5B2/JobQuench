package com.jobquench.service;

import com.jobquench.entity.SystemSetting;
import com.jobquench.exception.BadRequestException;
import com.jobquench.repository.SystemSettingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/** Runtime-configurable settings: database values override the defaults from application.properties. */
@Service
public class SettingsService {
    public static final String W_SKILLS = "matching.weight.skills";
    public static final String W_CGPA = "matching.weight.cgpa";
    public static final String W_DEPARTMENT = "matching.weight.department";
    public static final String W_GRAD_YEAR = "matching.weight.graduation-year";
    public static final String W_ACADEMIC = "matching.weight.academic";
    public static final String W_PREFERENCE = "matching.weight.preference";
    public static final String EMAIL_ENABLED = "notification.email.enabled";
    public static final String DEADLINE_DAYS = "notification.deadline-reminder-days";
    public static final String INTERVIEW_HOURS = "notification.interview-reminder-hours";
    public static final String ALLOW_WITHDRAW = "application.allow-withdraw";
    public static final String BANNER = "system.announcement";

    private final SystemSettingRepository repository;
    private final Map<String, String> defaults = new LinkedHashMap<>();

    public SettingsService(SystemSettingRepository repository,
                           @Value("${app.matching.weight.skills:40}") String wSkills,
                           @Value("${app.matching.weight.cgpa:20}") String wCgpa,
                           @Value("${app.matching.weight.department:15}") String wDept,
                           @Value("${app.matching.weight.graduation-year:15}") String wYear,
                           @Value("${app.matching.weight.academic:10}") String wAcademic,
                           @Value("${app.matching.weight.preference:0}") String wPref,
                           @Value("${app.scheduler.deadline-reminder-days:2}") String deadlineDays,
                           @Value("${app.scheduler.interview-reminder-hours:24}") String interviewHours) {
        this.repository = repository;
        defaults.put(W_SKILLS, wSkills);
        defaults.put(W_CGPA, wCgpa);
        defaults.put(W_DEPARTMENT, wDept);
        defaults.put(W_GRAD_YEAR, wYear);
        defaults.put(W_ACADEMIC, wAcademic);
        defaults.put(W_PREFERENCE, wPref);
        defaults.put(EMAIL_ENABLED, "true");
        defaults.put(DEADLINE_DAYS, deadlineDays);
        defaults.put(INTERVIEW_HOURS, interviewHours);
        defaults.put(ALLOW_WITHDRAW, "true");
        defaults.put(BANNER, "");
    }

    @Transactional(readOnly = true)
    public String get(String key) {
        return repository.findBySettingKey(key).map(SystemSetting::getSettingValue).orElse(defaults.get(key));
    }

    public double getDouble(String key) {
        try {
            return Double.parseDouble(get(key));
        } catch (Exception e) {
            return Double.parseDouble(defaults.getOrDefault(key, "0"));
        }
    }

    public int getInt(String key) { return (int) Math.round(getDouble(key)); }

    public boolean getBoolean(String key) { return Boolean.parseBoolean(get(key)); }

    @Transactional(readOnly = true)
    public Map<String, String> all() {
        Map<String, String> result = new LinkedHashMap<>(defaults);
        repository.findAll().forEach(s -> {
            if (defaults.containsKey(s.getSettingKey())) result.put(s.getSettingKey(), s.getSettingValue());
        });
        return result;
    }

    @Transactional
    public Map<String, String> update(Map<String, String> values) {
        for (Map.Entry<String, String> e : values.entrySet()) {
            String key = e.getKey();
            String value = e.getValue() == null ? "" : e.getValue().trim();
            if (!defaults.containsKey(key)) throw new BadRequestException("Unknown setting: " + key);
            if (key.startsWith("matching.weight.") || key.equals(DEADLINE_DAYS) || key.equals(INTERVIEW_HOURS)) {
                try {
                    if (Double.parseDouble(value) < 0) throw new NumberFormatException();
                } catch (NumberFormatException ex) {
                    throw new BadRequestException("Setting " + key + " must be a non-negative number");
                }
            } else if (key.equals(EMAIL_ENABLED) || key.equals(ALLOW_WITHDRAW)) {
                if (!value.equals("true") && !value.equals("false")) {
                    throw new BadRequestException("Setting " + key + " must be true or false");
                }
            }
            SystemSetting s = repository.findBySettingKey(key).orElseGet(() -> new SystemSetting(key, value));
            s.setSettingValue(value);
            repository.save(s);
        }
        return all();
    }
}
