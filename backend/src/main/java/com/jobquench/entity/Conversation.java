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

@Entity @Table(name = "conversations")
@Getter @Setter @NoArgsConstructor
public class Conversation extends BaseEntity {
    @Column(name = "last_message_at")
    private LocalDateTime lastMessageAt;
}
