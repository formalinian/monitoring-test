package ru.sbrf.monitoringtest.entity.task;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;
import ru.sbrf.monitoringtest.entity.relation.HasAdditionalCondition;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@CardLink(taskCode = AdditionalConditionMonitoringTask.TASK_CODE,
        taskName = "Мониторинг дополнительного условия", cardClass = AdditionalCondition.class)
@Table(name = "additional_condition_monitoring")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class AdditionalConditionMonitoringTask extends BaseMonitoringTaskEntity<AdditionalCondition>
        implements HasAdditionalCondition {
    @Transient
    public static final String TASK_CODE = "ADDITIONAL_CONDITION_MONITORING";

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonProperty(required = true)
    @JoinColumn(name = "additional_condition_id")
    private AdditionalCondition additionalCondition;

    @Column(name = "is_monitoring_required")
    private Boolean isMonitoringRequired;

    @Column(name = "monitoring_result")
    private String monitoringResult;

    @Column(name = "employee_comment")
    private String employeeComment;

    @Column(name = "next_monitoring_date")
    private LocalDate nextMonitoringDate;

    @Column(name = "document_id")
    private UUID documentId;

    @Override
    public AdditionalCondition getMonitoringCard() {
        return additionalCondition;
    }

    @Override
    public void setMonitoringCard(AdditionalCondition cardEntity) {
        this.additionalCondition = cardEntity;
    }

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
