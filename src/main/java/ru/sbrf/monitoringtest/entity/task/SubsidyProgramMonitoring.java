package ru.sbrf.monitoringtest.entity.task;

import com.fasterxml.jackson.annotation.JsonProperty;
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
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.DynamicUpdate;

import ru.sbrf.monitoringtest.entity.card.LoanAgreement;
import ru.sbrf.monitoringtest.entity.relation.HasLoanAgreement;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@CardLink(
        taskCode = SubsidyProgramMonitoring.TASK_CODE,
        taskName = "Мониторинг специализированных программ поддержки бизнеса",
        cardClass = LoanAgreement.class
)
@Table(name = "subsidy_program_monitoring")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class SubsidyProgramMonitoring extends BaseMonitoringTaskEntity<LoanAgreement> implements HasLoanAgreement {
    @Transient
    public static final String TASK_CODE = "SUBSIDY_PROGRAM_MONITORING";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_agreement_id")
    @JsonProperty(required = true)
    private LoanAgreement loanAgreement;

    @OneToMany(mappedBy = "subsidyProgramMonitoring", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<SignalByCriteria> signalsByCriteria = new ArrayList<>();

    public void setSignalsByCriteria(List<SignalByCriteria> signalsByCriteria) {
        this.signalsByCriteria = Objects.requireNonNullElseGet(signalsByCriteria, ArrayList::new);
        this.signalsByCriteria.forEach(child -> child.setSubsidyProgramMonitoring(this));
    }

    @OneToMany(mappedBy = "subsidyProgramMonitoring", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference
    private List<SubsidyProgramAction> subsidyProgramActions = new ArrayList<>();

    public void setSubsidyProgramActions(List<SubsidyProgramAction> subsidyProgramActions) {
        this.subsidyProgramActions = Objects.requireNonNullElseGet(subsidyProgramActions, ArrayList::new);
        this.subsidyProgramActions.forEach(child -> child.setSubsidyProgramMonitoring(this));
    }

    @OneToOne(mappedBy = "subsidyProgramMonitoring", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private FinalChange finalChange;

    public void setFinalChange(FinalChange finalChange) {
        this.finalChange = finalChange;
        if (this.finalChange != null) {
            this.finalChange.setSubsidyProgramMonitoring(this);
        }
    }

    @Column(name = "status_manual_notification")
    private String statusManualNotification;

    @Column(name = "date_manual_notification")
    private LocalDateTime dateManualNotification;

    @Column(name = "status_manual_rate_change")
    private String statusManualRateChange;

    @Column(name = "date_manual_rate_change")
    private LocalDateTime dateManualRateChange;

    @Column(name = "status_manual_property_change")
    private String statusManualPropertyChange;

    @Column(name = "date_manual_property_change")
    private LocalDateTime dateManualPropertyChange;

    @Column(name = "status_rate_info_input")
    private String statusRateInfoInput;

    @Column(name = "date_rate_info_input")
    private LocalDateTime dateRateInfoInput;

    @Column(name = "postal_template_code")
    private String postalTemplateCode;

    @Column(name = "russian_post_tracking")
    private String russianPostTracking;

    @Column(name = "sber_docs_number")
    private String sberDocsNumber;

    @Column(name = "flag_no_actual_signals")
    private Boolean flagNoActualSignals;

    @Column(name = "gp_code")
    private String gpCode;

    @Override
    public void setMonitoringCard(LoanAgreement cardEntity) {
        this.loanAgreement = cardEntity;
    }

    @Override
    public LoanAgreement getMonitoringCard() {
        return loanAgreement;
    }

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
