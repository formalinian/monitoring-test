package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.EarlyRepaymentLoanTask;

import java.util.UUID;

public interface EarlyRepaymentLoanTaskRepository extends JpaRepository<EarlyRepaymentLoanTask, UUID> {
}
