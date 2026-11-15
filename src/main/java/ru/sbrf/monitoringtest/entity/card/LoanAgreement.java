package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "loan_agreement")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class LoanAgreement extends BaseMonitoringCardEntity {
    @OneToMany(mappedBy = "loanAgreement", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<SubsidyProgram> subsidyPrograms = new ArrayList<>();

    public SubsidyProgram addSubsidyProgram(SubsidyProgram subsidyProgram) {
        subsidyProgram.setLoanAgreement(this);
        this.subsidyPrograms.add(subsidyProgram);
        setUpdatedAt(LocalDateTime.now());
        return subsidyProgram;
    }

    public void setSubsidyPrograms(List<SubsidyProgram> subsidyPrograms) {
        this.subsidyPrograms = Objects.requireNonNullElseGet(subsidyPrograms, ArrayList::new);
        this.subsidyPrograms.forEach(child -> child.setLoanAgreement(this));
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    @JsonBackReference
    private Client client;

    @OneToMany(mappedBy = "loanAgreement", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<OverdraftLimitPeriod> overdraftLimitPeriodList = new ArrayList<>();

    public void setOverdraftLimitPeriodList(List<OverdraftLimitPeriod> overdraftLimitPeriodList) {
        this.overdraftLimitPeriodList = Objects.requireNonNullElseGet(overdraftLimitPeriodList, ArrayList::new);
        this.overdraftLimitPeriodList.forEach(child -> child.setLoanAgreement(this));
    }

    @OneToOne(mappedBy = "loanAgreement", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private InterestRateInfo interestRateInfo;

    public void setInterestRateInfo(InterestRateInfo interestRateInfo) {
        this.interestRateInfo = interestRateInfo;
        if (this.interestRateInfo != null) {
            this.interestRateInfo.setLoanAgreement(this);
        }
    }

    @OneToMany(mappedBy = "loanAgreement", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<InterestRateAccount> interestRateAccounts = new ArrayList<>();

    public void setInterestRateAccounts(List<InterestRateAccount> interestRateAccounts) {
        this.interestRateAccounts = Objects.requireNonNullElseGet(interestRateAccounts, ArrayList::new);
        this.interestRateAccounts.forEach(child -> child.setLoanAgreement(this));
    }

    @OneToMany(mappedBy = "loanAgreement", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<PolicyData> policyDatas = new ArrayList<>();

    public void setPolicyDatas(List<PolicyData> policyDatas) {
        this.policyDatas = Objects.requireNonNullElseGet(policyDatas, ArrayList::new);
        this.policyDatas.forEach(child -> child.setLoanAgreement(this));
    }

    @OneToMany(mappedBy = "loanAgreement", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<AdditionalCondition> additionalConditions = new ArrayList<>();

    public void setAdditionalConditions(List<AdditionalCondition> additionalConditions) {
        this.additionalConditions = Objects.requireNonNullElseGet(additionalConditions, ArrayList::new);
        this.additionalConditions.forEach(child -> child.setLoanAgreement(this));
    }

    @Column(name = "eks_id")
    private String eksId;

    @Column(name = "kul_id")
    private String kulId;

    @Column(name = "agreement_number")
    private String agreementNumber;
}
