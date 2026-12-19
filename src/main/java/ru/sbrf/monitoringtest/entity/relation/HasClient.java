package ru.sbrf.monitoringtest.entity.relation;

import ru.sbrf.monitoringtest.entity.card.Client;

public interface HasClient extends HasCard {
    Client getClient();

    void setClient(Client client);
}
