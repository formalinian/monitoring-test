package ru.sbrf.monitoringtest.entity.card;

import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.BaseEntity;

@Getter
@Setter
@MappedSuperclass
public abstract class BaseMonitoringCardEntity extends BaseEntity {
    private String cardStatus;
}
