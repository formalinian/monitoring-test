package ru.sbrf.monitoringtest.service.explorer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Table;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ClassUtils;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.core.support.DefaultRepositoryMetadata;
import org.springframework.stereotype.Service;
import ru.sbrf.monitoringtest.entity.BaseEntity;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.entity.task.CardLink;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
public class AnnotatedTaskEntityRepositoryExplorerImpl implements EntityRepositoryExplorer {
    private final Map<String, Class<? extends BaseMonitoringTaskEntity>> taskCodeToTaskClassMap = new HashMap<>();
    private final Map<Class<? extends BaseMonitoringTaskEntity>, Class<? extends BaseMonitoringCardEntity>> taskClassToCardClassMap = new HashMap<>();
    private final Map<Class<? extends BaseMonitoringCardEntity>, JpaRepository<? extends BaseMonitoringCardEntity, UUID>> cardClassToCardRepositoryMap
            = new HashMap<>();
    private final Map<Class<? extends BaseMonitoringTaskEntity>, JpaRepository<? extends BaseMonitoringTaskEntity, UUID>> taskClassToTaskRepositoryMap
            = new HashMap<>();
    private final Map<Class<? extends BaseMonitoringTaskEntity>, String> taskClassToTaskNameMap = new HashMap<>();
    private final Map<Class<? extends BaseMonitoringTaskEntity>, List<Class<?>>> taskClassToInterfacesMap = new HashMap<>();
    private final Map<String, Class<? extends BaseMonitoringCardEntity>> cardCodeToCardClassMap = new HashMap<>();

    public AnnotatedTaskEntityRepositoryExplorerImpl(
            List<? extends JpaRepository<? extends BaseMonitoringTaskEntity, UUID>> taskRepositoryList,
            List<? extends JpaRepository<? extends BaseMonitoringCardEntity, UUID>> cardRepositoryList,
            EntityManager entityManager) {
        var entityTypeSet = entityManager.getMetamodel().getEntities()
                .stream()
                .filter(entity -> BaseMonitoringTaskEntity.class.isAssignableFrom(entity.getJavaType()))
                .collect(Collectors.toSet());

        for (var entityType : entityTypeSet) {
            if (!entityType.getJavaType().isAnnotationPresent(CardLink.class)) {
                throw new IllegalStateException("Не указана аннотация CardLink над классом %s".formatted(entityType.getJavaType()));
            }
            CardLink annotation = entityType.getJavaType().getAnnotation(CardLink.class);
            if (taskCodeToTaskClassMap.containsKey(annotation.taskCode())) {
                throw new IllegalStateException("У аннотации CardLink над классом %s не уникальный taskCode".formatted(entityType.getJavaType()));
            }

            var taskClass = (Class<? extends BaseMonitoringTaskEntity>) entityType.getJavaType();
            taskCodeToTaskClassMap.put(annotation.taskCode(), taskClass);
            taskClassToCardClassMap.put(taskClass, annotation.cardClass());
            taskClassToTaskNameMap.put(taskClass, annotation.taskName());
            taskClassToInterfacesMap.put(taskClass, ClassUtils.getAllInterfaces(taskClass));

            for (var cardRepository : cardRepositoryList) {
                var cardClassFromRepository = getEntityTypeOfRepository(cardRepository);
                if (cardClassFromRepository.equals(annotation.cardClass())) {
                    cardClassToCardRepositoryMap.put(annotation.cardClass(), cardRepository);
                }
            }
            for (var taskRepository : taskRepositoryList) {
                var taskFromRepository = getEntityTypeOfRepository(taskRepository);
                if (taskFromRepository.equals(taskClass)) {
                    taskClassToTaskRepositoryMap.put(taskClass, taskRepository);
                }
            }
        }

        for (var entityType : entityManager.getMetamodel().getEntities()) {
            Class<?> cardClass = entityType.getJavaType();
            if (BaseMonitoringCardEntity.class.isAssignableFrom(cardClass)) {
                cardCodeToCardClassMap.put(cardCodeOf(cardClass), (Class<? extends BaseMonitoringCardEntity>) cardClass);
            }
        }
    }

    /**
     * Код карточки берётся из имени её таблицы: таблица additional_condition — карточка ADDITIONAL_CONDITION.
     */
    private String cardCodeOf(Class<?> cardClass) {
        Table table = cardClass.getAnnotation(Table.class);
        if (table == null) {
            throw new IllegalStateException("Не указано имя таблицы над классом %s".formatted(cardClass));
        }
        return table.name().toUpperCase(Locale.ROOT);
    }

    @Override
    public JpaRepository<? extends BaseMonitoringCardEntity, UUID> getMonitoringCardRepositoryByMonitoringTaskCode(String taskCode) {
        var taskClass = taskCodeToTaskClassMap.get(taskCode);
        var cardClass = taskClassToCardClassMap.get(taskClass);
        JpaRepository<? extends BaseMonitoringCardEntity, UUID> cardRepository = cardClassToCardRepositoryMap.get(cardClass);
        if (cardRepository != null) {
            return cardRepository;
        } else {
            throw new RepositoryNotFoundException("Monitoring Card репозиторий для taskCode [%s] отсутствует", taskCode);
        }
    }

    @Override
    public JpaRepository<? extends BaseMonitoringTaskEntity, UUID> getMonitoringTaskRepositoryByMonitoringTaskCode(String taskCode) {
        Class<? extends BaseMonitoringTaskEntity> taskClass = taskCodeToTaskClassMap.get(taskCode);
        JpaRepository<? extends BaseMonitoringTaskEntity, UUID> taskRepository = taskClassToTaskRepositoryMap.get(taskClass);
        if (taskRepository != null) {
            return taskRepository;
        } else {
            throw new RepositoryNotFoundException("Monitoring Task репозиторий для taskCode [%s] отсутствует", taskCode);
        }
    }

    @Override
    public Class<? extends BaseMonitoringTaskEntity> getTaskClassByTaskCode(String taskCode) {
        return taskCodeToTaskClassMap.get(taskCode);
    }

    @Override
    public JpaRepository<? extends BaseMonitoringCardEntity, UUID> getMonitoringCardRepositoryByCardCode(String cardCode) {
        var cardClass = cardCodeToCardClassMap.get(cardCode);
        var cardRepository = cardClassToCardRepositoryMap.get(cardClass);
        if (cardRepository != null) {
            return cardRepository;
        }
        throw new RepositoryNotFoundException("Monitoring Card репозиторий для cardCode [%s] отсутствует", cardCode);
    }

    @Override
    public Map<String, Class<? extends BaseMonitoringTaskEntity>> getKnownTaskEntities() {
        return taskCodeToTaskClassMap;
    }

    @Override
    public Map<String, Class<? extends BaseMonitoringCardEntity>> getKnownCardEntities() {
        return cardCodeToCardClassMap;
    }

    @Override
    public String getTaskCodeByTaskClass(Class<? extends BaseMonitoringTaskEntity> taskClass) {
        return taskCodeToTaskClassMap
                .entrySet()
                .stream()
                .filter(entry -> taskClass.equals(entry.getValue()))
                .findFirst()
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    @Override
    public String getTaskNameByTaskClass(Class<? extends BaseMonitoringTaskEntity> taskClass) {
        return taskClassToTaskNameMap.get(taskClass);
    }

    @Override
    public Class<? extends BaseMonitoringCardEntity> getCardClassByTaskClass(Class<? extends BaseMonitoringTaskEntity> clazz) {
        return taskClassToCardClassMap.get(clazz);
    }

    @Override
    public List<Class<?>> getInterfacesByTaskClass(Class<? extends BaseMonitoringTaskEntity> clazz) {
        return taskClassToInterfacesMap.get(clazz);
    }

    private <T extends BaseEntity> Class<? extends T> getEntityTypeOfRepository(JpaRepository<? extends T, UUID> repository) {
        try {
            Class<?> realInterface = repository.getClass().getInterfaces()[0];
            return (Class<? extends T>) new DefaultRepositoryMetadata(realInterface).getDomainType();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
