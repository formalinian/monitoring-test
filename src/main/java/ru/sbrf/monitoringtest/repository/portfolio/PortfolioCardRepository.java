package ru.sbrf.monitoringtest.repository.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.card.portfolio.PortfolioCard;

import java.util.UUID;

public interface PortfolioCardRepository extends JpaRepository<PortfolioCard, UUID> {
}
