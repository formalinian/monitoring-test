package ru.sbrf.monitoringtest.repository.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.portfolio.VerificationTask;

import java.util.UUID;

public interface VerificationTaskRepository extends JpaRepository<VerificationTask, UUID> {
}
