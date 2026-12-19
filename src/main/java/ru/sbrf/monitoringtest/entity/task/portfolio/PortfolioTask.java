package ru.sbrf.monitoringtest.entity.task.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.portfolio.PortfolioCard;
import ru.sbrf.monitoringtest.entity.relation.HasClient;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.entity.task.CardLink;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_portfolio_task")
@CardLink(taskCode = PortfolioTask.CODE, taskName = "Проверка портфеля", cardClass = PortfolioCard.class)
@DynamicUpdate
@Getter
@Setter
public class PortfolioTask extends BaseMonitoringTaskEntity<PortfolioCard> implements HasClient {
    public static final String CODE = "DEEP_PORTFOLIO";

    @ManyToOne(fetch = LAZY, optional = false)
    private Client client;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "monitoring_card_id", nullable = false)
    private PortfolioCard monitoringCard;

    @OneToMany(mappedBy = "portfolio", cascade = ALL, orphanRemoval = true)
    @OrderBy("ratingCode")
    private List<RatingTask> ratings = new ArrayList<>();

    @Override
    public List<? extends BaseMonitoringCardEntity> getUpdatableCards() {
        return List.of(client, monitoringCard);
    }

    @Override
    public String getTaskCode() {
        return CODE;
    }
}
