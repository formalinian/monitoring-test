package ru.sbrf.monitoringtest.entity.relation;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;

public interface HasLoanAgreement extends HasClient {
    @JsonProperty("loanAgreement")
    LoanAgreement getLoanAgreement();

    void setLoanAgreement(LoanAgreement loanAgreement);

    @Override
    default Client getClient() {
        return getLoanAgreement().getClient();
    }

    @Override
    default void setClient(Client client) {
        getLoanAgreement().setClient(client);
    }
}
