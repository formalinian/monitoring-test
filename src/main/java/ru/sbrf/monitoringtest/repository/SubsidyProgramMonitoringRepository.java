package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.SubsidyProgramMonitoring;

import java.util.UUID;

public interface SubsidyProgramMonitoringRepository extends JpaRepository<SubsidyProgramMonitoring, UUID> {
}
