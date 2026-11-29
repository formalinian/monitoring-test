package ru.sbrf.monitoringtest.entity.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonMerge;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import ru.sbrf.monitoringtest.entity.BaseEntity;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.relation.HasClient;
import ru.sbrf.monitoringtest.entity.relation.HasLoanAgreement;

import java.time.LocalDateTime;
import java.util.List;

@MappedSuperclass
@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer"})
public abstract class BaseMonitoringTaskEntity<T extends BaseMonitoringCardEntity> extends BaseEntity {
    @Transient
    @Builder.Default
    private BusinessObjectTypeEnum businessObjectType = BusinessObjectTypeEnum.MONITORING;

    @Column(name = "task_status")
    private String taskStatus;

    @Column(name = "deadline")
    private LocalDateTime deadline;

    @Column(name = "period_number")
    private Integer periodNumber;

    @Column(name = "period_year")
    private Integer periodYear;

    public abstract void setMonitoringCard(T cardEntity);

    @JsonProperty("monitoringCard")
    @JsonMerge
    public abstract T getMonitoringCard();

    @JsonProperty("taskCode")
    public abstract String getTaskCode();

    @JsonIgnore
    public List<? extends BaseMonitoringCardEntity> getUpdatableCards() {
        if (this instanceof HasClient clientTask) {
            return List.of(clientTask.getClient());
        }
        return List.of(getMonitoringCard());
    }

    @JsonIgnore
    public SearchIdentifiers toSearchIdentifiers() {
        SearchIdentifiers searchIdentifiers = new SearchIdentifiers();
        if (this instanceof HasClient clientTask) {
            searchIdentifiers.setInn(clientTask.getClient().getInn());
            searchIdentifiers.setEpkId(clientTask.getClient().getEpkId());
        }
        if (this instanceof HasLoanAgreement loanAgreementTask) {
            searchIdentifiers.setEksId(loanAgreementTask.getLoanAgreement().getEksId());
            searchIdentifiers.setKulId(loanAgreementTask.getLoanAgreement().getKulId());
            searchIdentifiers.setAgreementNumber(loanAgreementTask.getLoanAgreement().getAgreementNumber());
        }
        return searchIdentifiers;
    }
}
