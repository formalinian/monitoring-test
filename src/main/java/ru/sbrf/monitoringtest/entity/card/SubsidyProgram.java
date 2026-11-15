package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.BaseEntity;

@Getter
@Setter
@Entity
@Table(name = "subsidy_program")
public class SubsidyProgram extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_agreement_id", nullable = false)
    @JsonBackReference("loan-subsidy-programs")
    private LoanAgreement loanAgreement;

    private String gpCode;
    private String programName;
}
