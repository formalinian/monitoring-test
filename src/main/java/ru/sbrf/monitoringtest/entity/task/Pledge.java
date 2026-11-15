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
@Table(name = "pledge")
public class Pledge extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pledge_monitoring_id", nullable = false)
    @JsonBackReference("task-pledges")
    private PledgeMonitoring pledgeMonitoring;

    private String pledgeNumber;
    private String pledgeStatus;
}
