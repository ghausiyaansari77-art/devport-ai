package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "system_audit_logs")
public class SystemAuditLogRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String actorUsername;
    private String actionType;   // "SYNC_TRIGGERED", "PLAN_UPGRADED", "DATA_EXPORTED", "ACCOUNT_PURGED", "AI_REPORT_SAVED"
    private String resourceTarget;
    private String details;
    private String timestamp;
}
