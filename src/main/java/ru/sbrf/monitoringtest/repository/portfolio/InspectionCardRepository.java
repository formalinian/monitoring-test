package ru.sbrf.monitoringtest.repository.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.card.portfolio.InspectionCard;

import java.util.UUID;

public interface InspectionCardRepository extends JpaRepository<InspectionCard, UUID> {
}
