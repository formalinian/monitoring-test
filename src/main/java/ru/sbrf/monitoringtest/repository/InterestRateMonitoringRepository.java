package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.InterestRateMonitoring;

import java.util.UUID;

public interface InterestRateMonitoringRepository extends JpaRepository<InterestRateMonitoring, UUID> {
}
