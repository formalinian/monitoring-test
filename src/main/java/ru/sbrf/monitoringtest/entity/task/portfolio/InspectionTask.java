package ru.sbrf.monitoringtest.entity.task.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.portfolio.InspectionCard;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.entity.task.CardLink;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_inspection_task")
@CardLink(taskCode = InspectionTask.CODE, taskName = "Выездная проверка", cardClass = InspectionCard.class)
@DynamicUpdate
@Getter
@Setter
public class InspectionTask extends BaseMonitoringTaskEntity<InspectionCard> {
    public static final String CODE = "DEEP_INSPECTION";

    @ManyToOne(fetch = LAZY)
    @JoinColumn(updatable = false)
    private RatingTask rating;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "monitoring_card_id", nullable = false)
    private InspectionCard monitoringCard;

    @OneToMany(mappedBy = "inspection", cascade = ALL, orphanRemoval = true)
    private List<Finding> findings = new ArrayList<>();

    @Override
    public String getTaskCode() {
        return CODE;
    }
}
