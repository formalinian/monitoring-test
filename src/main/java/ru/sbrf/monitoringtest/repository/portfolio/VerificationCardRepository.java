package ru.sbrf.monitoringtest.repository.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.card.portfolio.VerificationCard;

import java.util.UUID;

public interface VerificationCardRepository extends JpaRepository<VerificationCard, UUID> {
}
