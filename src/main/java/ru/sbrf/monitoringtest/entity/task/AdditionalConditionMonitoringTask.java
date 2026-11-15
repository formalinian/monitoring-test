package ru.sbrf.monitoringtest.entity.task;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;
import ru.sbrf.monitoringtest.entity.relation.HasAdditionalCondition;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "additional_condition_monitoring")
@DynamicUpdate
@CardLink(taskCode = AdditionalConditionMonitoringTask.TASK_CODE,
        taskName = "Мониторинг дополнительного условия", cardClass = AdditionalCondition.class)
public class AdditionalConditionMonitoringTask extends BaseMonitoringTaskEntity<AdditionalCondition>
        implements HasAdditionalCondition {
    public static final String TASK_CODE = "ADDITIONAL_CONDITION_MONITORING";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "additional_condition_id", nullable = false)
    private AdditionalCondition additionalCondition;

    private Boolean isMonitoringRequired;
    private String monitoringResult;
    private String employeeComment;
    private LocalDate nextMonitoringDate;
    private UUID documentId;

    @Override
    public AdditionalCondition getMonitoringCard() {
        return additionalCondition;
    }

    @Override
    public void setMonitoringCard(AdditionalCondition monitoringCard) {
        additionalCondition = monitoringCard;
    }

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
