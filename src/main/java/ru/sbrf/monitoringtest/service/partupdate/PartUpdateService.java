package ru.sbrf.monitoringtest.service.partupdate;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.TaskForFacadeService;
import ru.sbrf.monitoringtest.service.TaskService;
import ru.sbrf.monitoringtest.service.history.ChangeInitiatorInfoDto;
import ru.sbrf.monitoringtest.service.history.MonitoringTaskBoHistoryService;
import ru.sbrf.monitoringtest.service.patch.ObjectDifferenceService;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PartUpdateService {
    @PersistenceContext
    private EntityManager em;

    private final ObjectDifferenceService objectDifferenceService;
    private final TaskService taskService;
    private final TaskForFacadeService taskForFacadeService;
    private final MonitoringTaskBoHistoryService historyService;

    @Transactional
    public void apply(UUID id, String taskCode, Patch patch, ChangeInitiatorInfoDto changeInitiatorInfoDto) {
        BaseMonitoringTaskEntity<?> object = taskForFacadeService.getTaskObject(id, taskCode);
        log.debug("patch: {}", patch);

        JsonNode objectJson = objectDifferenceService.applyPatch(object, patch);

        BaseMonitoringTaskEntity<?> baseMonitoringTaskEntity = taskService.saveTask(objectJson);
        for (BaseMonitoringCardEntity updatableCard : baseMonitoringTaskEntity.getUpdatableCards()) {
            em.merge(updatableCard);
            log.debug("Карточка сохранена: {} {}", updatableCard.getClass().getSimpleName(), updatableCard.getId());
        }
        historyService.sendUpdateEvent(taskCode, id, patch, changeInitiatorInfoDto);
    }
}
