package ru.sbrf.monitoringtest.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.explorer.EntityRepositoryExplorer;
import ru.sbrf.monitoringtest.service.explorer.RepositoryNotFoundException;
import ru.sbrf.monitoringtest.service.serializer.TaskSerializer;

import java.util.UUID;

import static ru.sbrf.monitoringtest.service.ServiceException.Error.JSON_SERIALIZING_EXCEPTION;
import static ru.sbrf.monitoringtest.service.ServiceException.Error.TASK_NOT_FOUND;
import static ru.sbrf.monitoringtest.service.ServiceException.Error.TASK_REPOSITORY_NOT_FOUND;

@Slf4j
@Service
@RequiredArgsConstructor
@SuppressWarnings("rawtypes")
public class TaskForFacadeService {
    private final EntityRepositoryExplorer explorer;
    private final TaskSerializer serializer;

    @Transactional(readOnly = true)
    public String getSerializedTaskObject(UUID id, String taskCode) {
        BaseMonitoringTaskEntity taskEntity = getTaskObject(id, taskCode);
        try {
            String serializedTask = serializer.serializeTaskWithTaskCode(taskEntity);
            log.debug("Сериализованный объект [{}]: {}", taskCode, serializedTask);
            return serializedTask;
        } catch (JsonProcessingException e) {
            log.error("Ошибка сериализации для объекта с ID [{}]", id, e);
            throw new ServiceException(JSON_SERIALIZING_EXCEPTION, id);
        }
    }

    @Transactional(readOnly = true)
    public BaseMonitoringTaskEntity getTaskObject(UUID id, String taskCode) {
        JpaRepository<? extends BaseMonitoringTaskEntity, UUID> repository;
        try {
            repository = explorer.getMonitoringTaskRepositoryByMonitoringTaskCode(taskCode);
        } catch (RepositoryNotFoundException e) {
            log.error("Monitoring Task репозиторий для задач с taskCode [{}] отсутствует", taskCode);
            throw new ServiceException(TASK_REPOSITORY_NOT_FOUND, taskCode);
        }

        BaseMonitoringTaskEntity taskEntity = repository.findById(id).orElseThrow(() -> {
            log.error("Задача с ID [{}] не найдена", id);
            return new ServiceException(TASK_NOT_FOUND, id);
        });
        return taskEntity;
    }
}
