package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.BaseEntity;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "interest_rate_info")
public class InterestRateInfo extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_agreement_id", nullable = false)
    @JsonBackReference("loan-interest-rate")
    private LoanAgreement loanAgreement;

    private BigDecimal interestRate;
}
