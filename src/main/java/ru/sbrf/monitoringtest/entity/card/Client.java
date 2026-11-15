package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "client")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Client extends BaseMonitoringCardEntity {
    @Column(name = "epk_id")
    private String epkId;

    @OneToMany(mappedBy = "client", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @Builder.Default
    @JsonManagedReference
    private List<AlternativeEpk> alternativeEpkList = new ArrayList<>();

    @Column(name = "crm_id")
    private String crmId;

    @Column(name = "inn")
    private String inn;

    @Column(name = "kpp")
    private String kpp;

    @Column(name = "ogrn")
    private String ogrn;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "short_name")
    private String shortName;

    @Column(name = "opf")
    private String opf;

    @Column(name = "digital_user_id")
    private String digitalUserId;

    @Column(name = "registration_date")
    private LocalDate registrationDate;

    @Column(name = "credit_inspector_login")
    private String creditInspectorLogin;

    @OneToMany(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<Consent> consents = new ArrayList<>();

    public void setConsents(List<Consent> consents) {
        this.consents = Objects.requireNonNullElseGet(consents, ArrayList::new);
        this.consents.forEach(child -> child.setClient(this));
    }

    @OneToMany(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<LoanAgreement> loanAgreements = new ArrayList<>();

    public LoanAgreement addLoanAgreement(LoanAgreement loanAgreement) {
        loanAgreement.setClient(this);
        this.loanAgreements.add(loanAgreement);
        return loanAgreement;
    }

    @OneToMany(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<ClientProblemCriteria> clientProblemCriteriaList = new ArrayList<>();

    public void setClientProblemCriteriaList(List<ClientProblemCriteria> clientProblemCriteriaList) {
        this.clientProblemCriteriaList = Objects.requireNonNullElseGet(clientProblemCriteriaList, ArrayList::new);
        this.clientProblemCriteriaList.forEach(child -> child.setClient(this));
    }

    @OneToOne(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private DivisionInfo divisionInfo;

    public void setDivisionInfo(DivisionInfo divisionInfo) {
        this.divisionInfo = divisionInfo;
        if (this.divisionInfo != null) {
            this.divisionInfo.setClient(this);
        }
    }
}
