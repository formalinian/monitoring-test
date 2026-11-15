package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.AdditionalConditionMonitoringTask;

import java.util.UUID;

public interface AdditionalConditionMonitoringTaskRepository extends JpaRepository<AdditionalConditionMonitoringTask, UUID> {
}
