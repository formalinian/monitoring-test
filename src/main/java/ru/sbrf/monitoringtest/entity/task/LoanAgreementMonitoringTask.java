package ru.sbrf.monitoringtest.entity.task;

import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;
import ru.sbrf.monitoringtest.entity.relation.HasLoanAgreement;

@Getter
@Setter
@MappedSuperclass
public abstract class LoanAgreementMonitoringTask extends BaseMonitoringTaskEntity<LoanAgreement> implements HasLoanAgreement {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_agreement_id", nullable = false)
    private LoanAgreement loanAgreement;

    @Override
    public LoanAgreement getMonitoringCard() {
        return loanAgreement;
    }

    @Override
    public void setMonitoringCard(LoanAgreement monitoringCard) {
        loanAgreement = monitoringCard;
    }
}
