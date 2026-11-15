package ru.sbrf.monitoringtest.entity.task;

import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.relation.HasClient;

@Getter
@Setter
@MappedSuperclass
public abstract class ClientMonitoringTask extends BaseMonitoringTaskEntity<Client> implements HasClient {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Override
    public Client getMonitoringCard() {
        return client;
    }

    @Override
    public void setMonitoringCard(Client monitoringCard) {
        client = monitoringCard;
    }
}
