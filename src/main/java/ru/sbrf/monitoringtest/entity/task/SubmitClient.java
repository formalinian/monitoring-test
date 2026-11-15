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
@Table(name = "submit_client")
@DynamicUpdate
@CardLink(taskCode = SubmitClient.TASK_CODE, taskName = "Постановка клиента на мониторинг", cardClass = Client.class)
public class SubmitClient extends ClientMonitoringTask {
    public static final String TASK_CODE = "SUBMIT_CLIENT";

    private String submitSource;

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
