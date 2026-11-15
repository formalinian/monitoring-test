package ru.sbrf.monitoringtest.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.deserializer.TaskDeserializer;
import ru.sbrf.monitoringtest.service.explorer.EntityRepositoryExplorer;
import ru.sbrf.monitoringtest.service.explorer.RepositoryNotFoundException;
import ru.sbrf.monitoringtest.service.history.ChangeInitiatorInfoDto;
import ru.sbrf.monitoringtest.service.history.MonitoringTaskBoHistoryService;

import java.util.UUID;

import static ru.sbrf.monitoringtest.service.ServiceException.Error.OBJECT_NOT_SAVED;
import static ru.sbrf.monitoringtest.service.ServiceException.Error.REPOSITORY_NOT_FOUND;
import static ru.sbrf.monitoringtest.service.ServiceException.Error.UNKNOWN_TASK_CODE;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
@SuppressWarnings({"rawtypes", "unchecked"})
public class TaskService {
    private final EntityRepositoryExplorer explorer;
    private final TaskDeserializer deserializer;
    private final MonitoringTaskBoHistoryService historyService;

    public BaseMonitoringTaskEntity saveTask(JsonNode taskNode) {
        String taskCode = taskNode.get("taskCode").asText();
        return deserializeAndSave(taskCode, taskNode);
    }

    public BaseMonitoringTaskEntity createTask(String taskCode, JsonNode taskNode, ChangeInitiatorInfoDto changeInitiatorInfoDto) {
        BaseMonitoringTaskEntity taskEntity = deserializeAndSave(taskCode, taskNode);
        historyService.sendCreateEvent(taskCode, taskEntity, changeInitiatorInfoDto);
        return taskEntity;
    }

    private BaseMonitoringTaskEntity deserializeAndSave(String taskCode, JsonNode taskNode) {
        Class<? extends BaseMonitoringTaskEntity> taskClass = getAClass(taskCode);
        try {
            JpaRepository<BaseMonitoringTaskEntity, UUID> repository =
                    (JpaRepository<BaseMonitoringTaskEntity, UUID>) explorer.getMonitoringTaskRepositoryByMonitoringTaskCode(taskCode);
            BaseMonitoringTaskEntity baseMonitoringTaskEntity = deserializer.deserializeTask(taskNode, taskClass);
            repository.saveAndFlush(baseMonitoringTaskEntity);
            return baseMonitoringTaskEntity;
        } catch (RepositoryNotFoundException e) {
            log.error("Невозможно создать задачу: репозиторий для taskCode [{}] отсутствует", taskCode, e);
            throw new ServiceException(REPOSITORY_NOT_FOUND, e, taskCode);
        } catch (Exception e) {
            log.error("Ошибка сохранения объекта {}", taskClass.getSimpleName(), e);
            throw new ServiceException(OBJECT_NOT_SAVED, e, e.getMessage());
        }
    }

    private Class<? extends BaseMonitoringTaskEntity> getAClass(String taskCode) {
        Class<? extends BaseMonitoringTaskEntity> taskClass = explorer.getTaskClassByTaskCode(taskCode);
        if (taskClass == null) {
            log.error("Невозможно создать задачу: неизвестный taskCode [{}]", taskCode);
            throw new ServiceException(UNKNOWN_TASK_CODE, taskCode);
        }
        return taskClass;
    }
}
