package ru.sbrf.monitoringtest.entity.task;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.Client;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.OneToOne;

@Getter
@Setter
@Entity
@Table(name = "financial_position_monitoring")
@DynamicUpdate
@CardLink(taskCode = FinancialPositionMonitoring.TASK_CODE, taskName = "Мониторинг финансового положения", cardClass = Client.class)
public class FinancialPositionMonitoring extends ClientMonitoringTask {
    public static final String TASK_CODE = "FINANCIAL_POSITION_MONITORING";

    @OneToOne(mappedBy = "financialPositionMonitoring", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("task-financial-data")
    private FinancialData financialData;

    public void setFinancialData(FinancialData financialData) {
        this.financialData = financialData;
        if (financialData != null) {
            financialData.setFinancialPositionMonitoring(this);
        }
    }

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
