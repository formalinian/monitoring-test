package ru.sbrf.monitoringtest.service.explorer;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@SuppressWarnings("rawtypes")
public interface EntityRepositoryExplorer {
    JpaRepository<? extends BaseMonitoringCardEntity, UUID> getMonitoringCardRepositoryByMonitoringTaskCode(String taskCode);

    JpaRepository<? extends BaseMonitoringCardEntity, UUID> getMonitoringCardRepositoryByCardCode(String cardCode);

    JpaRepository<? extends BaseMonitoringTaskEntity, UUID> getMonitoringTaskRepositoryByMonitoringTaskCode(String taskCode);

    Class<? extends BaseMonitoringTaskEntity> getTaskClassByTaskCode(String taskCode);

    Map<String, Class<? extends BaseMonitoringTaskEntity>> getKnownTaskEntities();

    Map<String, Class<? extends BaseMonitoringCardEntity>> getKnownCardEntities();

    String getTaskCodeByTaskClass(Class<? extends BaseMonitoringTaskEntity> taskClass);

    String getTaskNameByTaskClass(Class<? extends BaseMonitoringTaskEntity> taskClass);

    Class<? extends BaseMonitoringCardEntity> getCardClassByTaskClass(Class<? extends BaseMonitoringTaskEntity> clazz);

    List<Class<?>> getInterfacesByTaskClass(Class<? extends BaseMonitoringTaskEntity> clazz);
}
