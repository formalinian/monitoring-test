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
@Table(name = "kvk_monitoring")
@DynamicUpdate
@CardLink(taskCode = KvkMonitoring.TASK_CODE, taskName = "Мониторинг КВК", cardClass = LoanAgreement.class)
public class KvkMonitoring extends LoanAgreementMonitoringTask {
    public static final String TASK_CODE = "KVK_MONITORING";

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
