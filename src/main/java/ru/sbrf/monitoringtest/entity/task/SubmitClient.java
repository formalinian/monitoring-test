package ru.sbrf.monitoringtest.entity.task;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.relation.HasClient;

@Entity
@CardLink(taskCode = SubmitClient.TASK_CODE, cardClass = Client.class, taskName = "Постановка клиента на мониторинг")
@Table(name = "submit_client")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class SubmitClient extends BaseMonitoringTaskEntity<Client> implements HasClient {
    @Transient
    public static final String TASK_CODE = "SUBMIT_CLIENT";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    @JsonProperty(required = true)
    private Client client;

    @Column(name = "submit_source")
    private String submitSource;

    @Override
    public void setMonitoringCard(Client cardEntity) {
        this.client = cardEntity;
    }

    @Override
    public Client getMonitoringCard() {
        return client;
    }

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
