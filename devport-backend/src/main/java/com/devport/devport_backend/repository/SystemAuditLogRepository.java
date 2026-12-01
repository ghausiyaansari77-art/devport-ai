package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.SystemAuditLogRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SystemAuditLogRepository extends JpaRepository<SystemAuditLogRecord, Long> {
    List<SystemAuditLogRecord> findTop30ByOrderByIdDesc();
}

