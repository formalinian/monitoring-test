package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "additional_condition")
@DynamicUpdate
public class AdditionalCondition extends BaseMonitoringCardEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_agreement_id", nullable = false)
    @JsonBackReference("loan-conditions")
    private LoanAgreement loanAgreement;

    private String pointAgreement;
    private String conditionShortName;
    private String conditionFullName;
    private Boolean isMonitoringRequired;
    private String monitoringRegularity;
    private String monitoringFrequency;
    private Integer dayOfTheMonth;
    private String countStartMonitoring;
    private LocalDate countStartMonitoringDate;
}
