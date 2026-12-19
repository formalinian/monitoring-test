package ru.sbrf.monitoringtest.entity.card.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_portfolio_card")
@DynamicUpdate
@Getter
@Setter
public class PortfolioCard extends BaseMonitoringCardEntity {
    @OneToOne(mappedBy = "portfolioCard", cascade = ALL, orphanRemoval = true, fetch = LAZY)
    private Summary summary;
}
