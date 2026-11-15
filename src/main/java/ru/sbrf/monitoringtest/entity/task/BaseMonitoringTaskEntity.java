package ru.sbrf.monitoringtest.entity.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.BaseEntity;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.relation.HasCard;
import ru.sbrf.monitoringtest.entity.relation.HasClient;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@MappedSuperclass
public abstract class BaseMonitoringTaskEntity<T extends BaseMonitoringCardEntity> extends BaseEntity implements HasCard {
    private String taskStatus;
    private LocalDateTime deadline;
    private Integer periodNumber;
    private Integer periodYear;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public String getBusinessObjectType() {
        return "MONITORING";
    }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public abstract String getTaskCode();

    @JsonProperty("monitoringCard")
    public abstract T getMonitoringCard();

    public abstract void setMonitoringCard(T monitoringCard);

    @JsonIgnore
    public List<? extends BaseMonitoringCardEntity> getUpdatableCards() {
        if (this instanceof HasClient task) {
            return List.of(task.getClient());
        }
        return List.of(getMonitoringCard());
    }
}
