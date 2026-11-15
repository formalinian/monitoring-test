package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDate;

@Entity
@Table(name = "additional_condition")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class AdditionalCondition extends BaseMonitoringCardEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_agreement_id")
    @JsonBackReference
    private LoanAgreement loanAgreement;

    @Column(name = "point_agreement")
    private String pointAgreement;

    @Column(name = "condition_short_name")
    private String conditionShortName;

    @Column(name = "condition_full_name")
    private String conditionFullName;

    @Column(name = "is_monitoring_required")
    private Boolean isMonitoringRequired;

    @Column(name = "monitoring_regularity")
    private String monitoringRegularity;

    @Column(name = "monitoring_frequency")
    private String monitoringFrequency;

    @Column(name = "day_of_the_month")
    private Integer dayOfTheMonth;

    @Column(name = "count_start_monitoring")
    private String countStartMonitoring;

    @Column(name = "count_start_monitoring_date")
    private LocalDate countStartMonitoringDate;
}
