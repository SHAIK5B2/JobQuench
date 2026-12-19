package com.jobquench.entity;

import com.jobquench.entity.enums.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Entity @Table(name = "system_settings")
@Getter @Setter @NoArgsConstructor
public class SystemSetting extends BaseEntity {
    @Column(name = "setting_key", nullable = false, unique = true, length = 100)
    private String settingKey;
    @Column(name = "setting_value", length = 500)
    private String settingValue;
    public SystemSetting(String key, String value) { this.settingKey = key; this.settingValue = value; }
}
