package ru.sbrf.monitoringtest.entity.task.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.portfolio.VerificationCard;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.entity.task.CardLink;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_verification_task")
@CardLink(taskCode = VerificationTask.CODE, taskName = "Проверка доказательств", cardClass = VerificationCard.class)
@DynamicUpdate
@Getter
@Setter
public class VerificationTask extends BaseMonitoringTaskEntity<VerificationCard> {
    public static final String CODE = "DEEP_VERIFICATION";

    @ManyToOne(fetch = LAZY)
    @JoinColumn(updatable = false)
    private FindingCheck findingCheck;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "monitoring_card_id", nullable = false)
    private VerificationCard monitoringCard;

    private String verificationCode;

    @OneToMany(mappedBy = "verification", cascade = ALL, orphanRemoval = true)
    @OrderBy("observationCode")
    private List<Observation> observations = new ArrayList<>();

    @Override
    public String getTaskCode() {
        return CODE;
    }
}
