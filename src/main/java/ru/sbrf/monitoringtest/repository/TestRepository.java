package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.Test;

import java.util.UUID;

public interface TestRepository extends JpaRepository<Test, UUID> {
}
