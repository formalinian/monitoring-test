package ru.sbrf.monitoringtest.entity.task.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.BaseEntity;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_observation_resolution")
@DynamicUpdate
@Getter
@Setter
public class ObservationResolution extends BaseEntity {
    @ManyToOne(fetch = LAZY, optional = false)
    private Observation observation;

    private String resolutionCode;

    @OneToMany(mappedBy = "resolution", cascade = ALL, orphanRemoval = true)
    @OrderBy("evidenceCode")
    private List<ResolutionEvidence> evidenceItems = new ArrayList<>();
}
