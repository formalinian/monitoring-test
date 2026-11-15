package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.task.KvkMonitoring;

import java.util.UUID;

public interface KvkMonitoringRepository extends JpaRepository<KvkMonitoring, UUID> {
}
