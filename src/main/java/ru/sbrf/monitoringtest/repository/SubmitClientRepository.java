package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.SubmitClient;

import java.util.UUID;

public interface SubmitClientRepository extends JpaRepository<SubmitClient, UUID> {
}
