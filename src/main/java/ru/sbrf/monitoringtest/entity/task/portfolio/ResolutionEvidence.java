package ru.sbrf.monitoringtest.entity.task.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.BaseEntity;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_resolution_evidence")
@DynamicUpdate
@Getter
@Setter
public class ResolutionEvidence extends BaseEntity {
    @ManyToOne(fetch = LAZY, optional = false)
    private ObservationResolution resolution;

    private String evidenceCode;
    private String note;
}
