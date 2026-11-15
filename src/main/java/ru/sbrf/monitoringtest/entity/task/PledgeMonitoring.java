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

@Getter
@Setter
@Entity
@Table(name = "pledge_monitoring")
@DynamicUpdate
@CardLink(taskCode = PledgeMonitoring.TASK_CODE, taskName = "Мониторинг залогов", cardClass = LoanAgreement.class)
public class PledgeMonitoring extends LoanAgreementMonitoringTask {
    public static final String TASK_CODE = "PLEDGE_MONITORING";

    @OneToMany(mappedBy = "pledgeMonitoring", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @JsonManagedReference("task-pledges")
    private List<Pledge> pledgeList = new ArrayList<>();

    public void setPledgeList(List<Pledge> pledgeList) {
        this.pledgeList = pledgeList == null ? new ArrayList<>() : pledgeList;
        this.pledgeList.forEach(pledge -> pledge.setPledgeMonitoring(this));
    }

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }
}
