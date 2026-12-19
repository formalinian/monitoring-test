package ru.sbrf.monitoringtest.repository.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.card.portfolio.RatingCard;

import java.util.UUID;

public interface RatingCardRepository extends JpaRepository<RatingCard, UUID> {
}
