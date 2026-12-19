package ru.sbrf.monitoringtest.repository.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.portfolio.RatingTask;

import java.util.UUID;

public interface RatingTaskRepository extends JpaRepository<RatingTask, UUID> {
}
