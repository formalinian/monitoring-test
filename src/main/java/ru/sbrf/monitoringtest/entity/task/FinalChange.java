package ru.sbrf.monitoringtest.entity.task;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.BaseEntity;

@Getter
@Setter
@Entity
@Table(name = "final_change")
public class FinalChange extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subsidy_program_monitoring_id", nullable = false)
    private SubsidyProgramMonitoring subsidyProgramMonitoring;

    private String decision;
}
