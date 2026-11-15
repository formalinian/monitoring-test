package ru.sbrf.monitoringtest.entity.task;

import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CardLink {
    String taskCode();
    String taskName();
    Class<? extends BaseMonitoringCardEntity> cardClass();
}
