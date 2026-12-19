package ru.sbrf.monitoringtest.entity.task.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.portfolio.RatingCard;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.entity.task.CardLink;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_rating_task")
@CardLink(taskCode = RatingTask.CODE, taskName = "Оценка рейтинга", cardClass = RatingCard.class)
@DynamicUpdate
@Getter
@Setter
public class RatingTask extends BaseMonitoringTaskEntity<RatingCard> {
    public static final String CODE = "DEEP_RATING";

    @ManyToOne(fetch = LAZY)
    @JoinColumn(updatable = false)
    private PortfolioTask portfolio;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "monitoring_card_id", nullable = false)
    private RatingCard monitoringCard;

    private String ratingCode;

    @OneToMany(mappedBy = "rating", cascade = ALL, orphanRemoval = true)
    private List<InspectionTask> inspections = new ArrayList<>();

    @Override
    public String getTaskCode() {
        return CODE;
    }
}
