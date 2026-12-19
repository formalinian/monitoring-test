package ru.sbrf.monitoringtest.entity.relation;

import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;

public interface HasAdditionalCondition extends HasLoanAgreement {
    AdditionalCondition getAdditionalCondition();

    void setAdditionalCondition(AdditionalCondition additionalCondition);

    @Override
    default LoanAgreement getLoanAgreement() {
        AdditionalCondition additionalCondition = getAdditionalCondition();
        return additionalCondition == null ? null : additionalCondition.getLoanAgreement();
    }

    @Override
    default void setLoanAgreement(LoanAgreement loan) {
        AdditionalCondition condition = getAdditionalCondition();
        if (condition != null) {
            condition.setLoanAgreement(loan);
        } else if (loan != null) {
            AdditionalCondition newCondition = new AdditionalCondition();
            newCondition.setLoanAgreement(loan);
            setAdditionalCondition(newCondition);
        }
    }
}
