package ru.sbrf.monitoringtest.entity.relation;

import com.fasterxml.jackson.annotation.JsonMerge;
import com.fasterxml.jackson.annotation.JsonProperty;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;

public interface HasLoanAgreement extends HasClient {
    @JsonProperty("loanAgreement")
    @JsonMerge
    LoanAgreement getLoanAgreement();

    void setLoanAgreement(LoanAgreement loanAgreement);

    @Override
    default Client getClient() {
        LoanAgreement loanAgreement = getLoanAgreement();
        return loanAgreement == null ? null : loanAgreement.getClient();
    }

    @Override
    default void setClient(Client client) {
        LoanAgreement loan = getLoanAgreement();
        if (loan != null) {
            loan.setClient(client);
        } else if (client != null) {
            LoanAgreement newLoan = new LoanAgreement();
            newLoan.setClient(client);
            setLoanAgreement(newLoan);
        }
    }
}
