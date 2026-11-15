package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.FinancialPositionMonitoring;

import java.util.UUID;

public interface FinancialPositionMonitoringRepository extends JpaRepository<FinancialPositionMonitoring, UUID> {
}
