package ru.sbrf.monitoringtest.repository.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.portfolio.InspectionTask;

import java.util.UUID;

public interface InspectionTaskRepository extends JpaRepository<InspectionTask, UUID> {
}
