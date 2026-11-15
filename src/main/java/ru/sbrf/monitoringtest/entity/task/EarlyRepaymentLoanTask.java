package ru.sbrf.monitoringtest.entity.task;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.Client;

@Getter
@Setter
@Entity
@Table(name = "early_repayment_loan")
@DynamicUpdate
@CardLink(taskCode = EarlyRepaymentLoanTask.TASK_CODE, taskName = "Досрочное погашение кредита", cardClass = Client.class)
public class EarlyRepaymentLoanTask extends ClientMonitoringTask {
    public static final String TASK_CODE = "EARLY_REPAYMENT_LOAN";

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
