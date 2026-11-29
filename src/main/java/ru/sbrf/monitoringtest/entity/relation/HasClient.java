package ru.sbrf.monitoringtest.entity.relation;

import com.fasterxml.jackson.annotation.JsonMerge;
import com.fasterxml.jackson.annotation.JsonProperty;
import ru.sbrf.monitoringtest.entity.card.Client;

public interface HasClient extends HasCard {
    @JsonProperty("client")
    @JsonMerge
    Client getClient();

    void setClient(Client client);
}
