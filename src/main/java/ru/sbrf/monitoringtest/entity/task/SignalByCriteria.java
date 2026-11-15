package ru.sbrf.monitoringtest.entity.task;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.BaseEntity;

@Getter
@Setter
@Entity
@Table(name = "signal_by_criteria")
public class SignalByCriteria extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subsidy_program_monitoring_id", nullable = false)
    @JsonBackReference("task-signals")
    private SubsidyProgramMonitoring subsidyProgramMonitoring;

    private String criteriaCode;
    private String signalStatus;
}
