package ru.sbrf.monitoringtest.entity.card.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;

@Entity
@Table(name = "deep_rating_card")
@DynamicUpdate
@Getter
@Setter
public class RatingCard extends BaseMonitoringCardEntity {
    private Integer score;
}
