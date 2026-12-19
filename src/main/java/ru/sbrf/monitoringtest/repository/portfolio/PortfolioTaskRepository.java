package ru.sbrf.monitoringtest.repository.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.portfolio.PortfolioTask;

import java.util.UUID;

public interface PortfolioTaskRepository extends JpaRepository<PortfolioTask, UUID> {
}
