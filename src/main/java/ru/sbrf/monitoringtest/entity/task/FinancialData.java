package ru.sbrf.monitoringtest.entity.task;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.BaseEntity;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "financial_data")
public class FinancialData extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financial_position_monitoring_id", nullable = false)
    @JsonBackReference("task-financial-data")
    private FinancialPositionMonitoring financialPositionMonitoring;

    private String positionStatus;
    private BigDecimal revenue;
}
