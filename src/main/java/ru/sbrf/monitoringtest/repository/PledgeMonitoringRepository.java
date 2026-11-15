package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.PledgeMonitoring;

import java.util.UUID;

public interface PledgeMonitoringRepository extends JpaRepository<PledgeMonitoring, UUID> {
}
