package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "client")
@DynamicUpdate
public class Client extends BaseMonitoringCardEntity {
    private String epkId;
    private String crmId;
    private String inn;
    private String kpp;
    private String ogrn;
    private String fullName;
    private String shortName;
    private String opf;
    private String digitalUserId;
    private LocalDate registrationDate;
    private String creditInspectorLogin;

    @OneToMany(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @JsonManagedReference("client-loans")
    private List<LoanAgreement> loanAgreements = new ArrayList<>();

    @OneToMany(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @JsonManagedReference("client-consents")
    private List<Consent> consents = new ArrayList<>();

    @OneToOne(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("client-division")
    private DivisionInfo divisionInfo;

    public void setLoanAgreements(List<LoanAgreement> loanAgreements) {
        this.loanAgreements = loanAgreements == null ? new ArrayList<>() : loanAgreements;
        this.loanAgreements.forEach(agreement -> agreement.setClient(this));
    }

    public LoanAgreement addLoanAgreement(LoanAgreement agreement) {
        agreement.setClient(this);
        loanAgreements.add(agreement);
        return agreement;
    }

    public void setConsents(List<Consent> consents) {
        this.consents = consents == null ? new ArrayList<>() : consents;
        this.consents.forEach(consent -> consent.setClient(this));
    }

    public void setDivisionInfo(DivisionInfo divisionInfo) {
        this.divisionInfo = divisionInfo;
        if (divisionInfo != null) {
            divisionInfo.setClient(this);
        }
    }
}
