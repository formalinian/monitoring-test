package ru.sbrf.monitoringtest.entity.task;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.CascadeType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.OneToOne;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "subsidy_program_monitoring")
@DynamicUpdate
@CardLink(taskCode = SubsidyProgramMonitoring.TASK_CODE, taskName = "Мониторинг специализированных программ поддержки бизнеса", cardClass = LoanAgreement.class)
public class SubsidyProgramMonitoring extends LoanAgreementMonitoringTask {
    public static final String TASK_CODE = "SUBSIDY_PROGRAM_MONITORING";

    @OneToMany(mappedBy = "subsidyProgramMonitoring", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @JsonManagedReference("task-signals")
    private List<SignalByCriteria> signalsByCriteria = new ArrayList<>();

    @OneToMany(mappedBy = "subsidyProgramMonitoring", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @JsonManagedReference("task-subsidy-actions")
    private List<SubsidyProgramAction> subsidyProgramActions = new ArrayList<>();

    @OneToOne(mappedBy = "subsidyProgramMonitoring", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("task-final-change")
    private FinalChange finalChange;

    private String statusManualNotification;
    private LocalDateTime dateManualNotification;
    private String statusManualRateChange;
    private LocalDateTime dateManualRateChange;
    private String statusManualPropertyChange;
    private LocalDateTime dateManualPropertyChange;
    private String statusRateInfoInput;
    private LocalDateTime dateRateInfoInput;
    private String postalTemplateCode;
    private String russianPostTracking;
    private String sberDocsNumber;
    private Boolean flagNoActualSignals;
    private String gpCode;

    public void setSignalsByCriteria(List<SignalByCriteria> signalsByCriteria) {
        this.signalsByCriteria = signalsByCriteria == null ? new ArrayList<>() : signalsByCriteria;
        this.signalsByCriteria.forEach(signal -> signal.setSubsidyProgramMonitoring(this));
    }

    public void setSubsidyProgramActions(List<SubsidyProgramAction> subsidyProgramActions) {
        this.subsidyProgramActions = subsidyProgramActions == null ? new ArrayList<>() : subsidyProgramActions;
        this.subsidyProgramActions.forEach(action -> action.setSubsidyProgramMonitoring(this));
    }

    public void setFinalChange(FinalChange finalChange) {
        this.finalChange = finalChange;
        if (finalChange != null) {
            finalChange.setSubsidyProgramMonitoring(this);
        }
    }

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
