package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;

import java.util.UUID;

public interface AdditionalConditionRepository extends JpaRepository<AdditionalCondition, UUID> {
}
