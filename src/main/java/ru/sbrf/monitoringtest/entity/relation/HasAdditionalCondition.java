package ru.sbrf.monitoringtest.entity.relation;

import com.fasterxml.jackson.annotation.JsonProperty;
import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;

public interface HasAdditionalCondition extends HasLoanAgreement {
    @JsonProperty("additionalCondition")
    AdditionalCondition getAdditionalCondition();

    void setAdditionalCondition(AdditionalCondition additionalCondition);

    @Override
    default LoanAgreement getLoanAgreement() {
        return getAdditionalCondition().getLoanAgreement();
    }

    @Override
    default void setLoanAgreement(LoanAgreement loanAgreement) {
        getAdditionalCondition().setLoanAgreement(loanAgreement);
    }

    @Override
    default Client getClient() {
        return getAdditionalCondition().getLoanAgreement().getClient();
    }

    @Override
    default void setClient(Client client) {
        getAdditionalCondition().getLoanAgreement().setClient(client);
    }
}
