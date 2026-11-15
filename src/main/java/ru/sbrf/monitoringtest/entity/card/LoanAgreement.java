package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "loan_agreement")
@DynamicUpdate
public class LoanAgreement extends BaseMonitoringCardEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    @JsonBackReference("client-loans")
    private Client client;

    private String eksId;
    private String kulId;
    private String agreementNumber;

    @OneToMany(mappedBy = "loanAgreement", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @JsonManagedReference("loan-conditions")
    private List<AdditionalCondition> additionalConditions = new ArrayList<>();

    @OneToMany(mappedBy = "loanAgreement", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @JsonManagedReference("loan-subsidy-programs")
    private List<SubsidyProgram> subsidyPrograms = new ArrayList<>();

    @OneToMany(mappedBy = "loanAgreement", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @JsonManagedReference("loan-overdraft-periods")
    private List<OverdraftLimitPeriod> overdraftLimitPeriodList = new ArrayList<>();

    @OneToOne(mappedBy = "loanAgreement", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("loan-interest-rate")
    private InterestRateInfo interestRateInfo;

    public void setAdditionalConditions(List<AdditionalCondition> additionalConditions) {
        this.additionalConditions = additionalConditions == null ? new ArrayList<>() : additionalConditions;
        this.additionalConditions.forEach(condition -> condition.setLoanAgreement(this));
    }

    public void setSubsidyPrograms(List<SubsidyProgram> subsidyPrograms) {
        this.subsidyPrograms = subsidyPrograms == null ? new ArrayList<>() : subsidyPrograms;
        this.subsidyPrograms.forEach(program -> program.setLoanAgreement(this));
    }

    public SubsidyProgram addSubsidyProgram(SubsidyProgram program) {
        program.setLoanAgreement(this);
        subsidyPrograms.add(program);
        setUpdatedAt(LocalDateTime.now());
        return program;
    }

    public void setOverdraftLimitPeriodList(List<OverdraftLimitPeriod> periods) {
        overdraftLimitPeriodList = periods == null ? new ArrayList<>() : periods;
        overdraftLimitPeriodList.forEach(period -> period.setLoanAgreement(this));
    }

    public void setInterestRateInfo(InterestRateInfo interestRateInfo) {
        this.interestRateInfo = interestRateInfo;
        if (interestRateInfo != null) {
            interestRateInfo.setLoanAgreement(this);
        }
    }
}
