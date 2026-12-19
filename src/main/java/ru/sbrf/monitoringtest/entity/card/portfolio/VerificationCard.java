package ru.sbrf.monitoringtest.entity.card.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;

@Entity
@Table(name = "deep_verification_card")
@DynamicUpdate
@Getter
@Setter
public class VerificationCard extends BaseMonitoringCardEntity {
    private Boolean verified;
}
