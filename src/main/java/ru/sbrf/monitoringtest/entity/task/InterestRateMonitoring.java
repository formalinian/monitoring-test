package ru.sbrf.monitoringtest.entity.task;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;

@Getter
@Setter
@Entity
@Table(name = "interest_rate_monitoring")
@DynamicUpdate
@CardLink(taskCode = InterestRateMonitoring.TASK_CODE, taskName = "Мониторинг процентной ставки", cardClass = LoanAgreement.class)
public class InterestRateMonitoring extends LoanAgreementMonitoringTask {
    public static final String TASK_CODE = "INTEREST_RATE_MONITORING";

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
